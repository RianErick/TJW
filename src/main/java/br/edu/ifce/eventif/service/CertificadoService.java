package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.Inscricao;
import br.edu.ifce.eventif.dto.Certificado;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class CertificadoService {

    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public CertificadoService(EventoRepository eventoRepository,
                              InscricaoRepository inscricaoRepository,
                              UsuarioService usuarioService,
                              Clock clock) {
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    /**
     * RF14 + RN07: só existe para evento ENCERRADO e com presença em ao menos uma atividade.
     */
    @Transactional(readOnly = true)
    public Certificado gerar(Long eventoId, String emailUsuario) {
        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
        if (!evento.isEncerrado()) {
            throw new RegraNegocioException("O certificado de \"" + evento.getTitulo()
                    + "\" fica disponível depois que o evento for encerrado.");
        }
        List<Atividade> atividades = inscricaoRepository
                .findByUsuarioEmailIgnoreCaseAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
                        emailUsuario, eventoId)
                .stream().map(Inscricao::getAtividade).toList();
        if (atividades.isEmpty()) {
            throw new RegraNegocioException("Você não tem presença registrada em nenhuma atividade de \""
                    + evento.getTitulo() + "\".");
        }
        int cargaHoraria = atividades.stream().mapToInt(Atividade::getCargaHoraria).sum();
        String nome = usuarioService.buscarPorEmail(emailUsuario).getNome();
        return new Certificado(nome, evento, atividades, cargaHoraria, LocalDate.now(clock));
    }

    /** EX03: o mesmo certificado em PDF (A4 paisagem), gerado com OpenPDF. */
    public byte[] gerarPdf(Certificado certificado) {
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4.rotate(), 60, 60, 50, 50);
        PdfWriter.getInstance(documento, saida);
        documento.open();

        Color verde = new Color(0x1B, 0x5E, 0x20);
        Font marca = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, verde);
        Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 34, verde);
        Font texto = FontFactory.getFont(FontFactory.HELVETICA, 14);
        Font destaque = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20);
        Font pequena = FontFactory.getFont(FontFactory.HELVETICA, 10, Color.DARK_GRAY);
        Font cabecalho = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.WHITE);

        Paragraph topo = new Paragraph("EventIF · IFCE Campus Fortaleza", marca);
        topo.setAlignment(Element.ALIGN_CENTER);
        documento.add(topo);

        Paragraph tituloP = new Paragraph("CERTIFICADO", titulo);
        tituloP.setAlignment(Element.ALIGN_CENTER);
        tituloP.setSpacingBefore(18);
        tituloP.setSpacingAfter(18);
        documento.add(tituloP);

        Paragraph corpo = new Paragraph();
        corpo.setAlignment(Element.ALIGN_CENTER);
        corpo.setLeading(24);
        corpo.add(new Chunk("Certificamos que ", texto));
        corpo.add(new Chunk(certificado.nomeParticipante(), destaque));
        corpo.add(new Chunk(" participou do evento ", texto));
        corpo.add(new Chunk(certificado.evento().getTitulo(), FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14)));
        corpo.add(new Chunk(", realizado em " + certificado.evento().getLocal()
                + ", de " + Formatos.data(certificado.evento().getDataInicio())
                + " a " + Formatos.data(certificado.evento().getDataFim())
                + ", com carga horária total de " + certificado.cargaHorariaTotal() + " horas.", texto));
        documento.add(corpo);

        PdfPTable tabela = new PdfPTable(new float[]{5, 2, 3, 1.4f});
        tabela.setWidthPercentage(90);
        tabela.setSpacingBefore(22);
        for (String coluna : List.of("Atividade", "Tipo", "Data", "Horas")) {
            PdfPCell celula = new PdfPCell(new Phrase(coluna, cabecalho));
            celula.setBackgroundColor(verde);
            celula.setPadding(6);
            tabela.addCell(celula);
        }
        for (Atividade atividade : certificado.atividades()) {
            tabela.addCell(celula(atividade.getTitulo(), pequena));
            tabela.addCell(celula(atividade.getTipo().getDescricao(), pequena));
            tabela.addCell(celula(Formatos.dataHora(atividade.getInicio()), pequena));
            tabela.addCell(celula(atividade.getCargaHoraria() + "h", pequena));
        }
        documento.add(tabela);

        Paragraph rodape = new Paragraph("Fortaleza, " + Formatos.data(certificado.emitidoEm())
                + "\nOrganização: " + certificado.evento().getOrganizador().getNome(), texto);
        rodape.setAlignment(Element.ALIGN_CENTER);
        rodape.setSpacingBefore(30);
        documento.add(rodape);

        documento.close();
        return saida.toByteArray();
    }

    private static PdfPCell celula(String valor, Font fonte) {
        PdfPCell celula = new PdfPCell(new Phrase(valor, fonte));
        celula.setPadding(5);
        return celula;
    }
}
