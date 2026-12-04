package br.edu.ifce.eventif.controller;

import br.edu.ifce.eventif.domain.Inscricao;
import br.edu.ifce.eventif.dto.Certificado;
import br.edu.ifce.eventif.service.CertificadoService;
import br.edu.ifce.eventif.service.InscricaoService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Área do participante. Em todos os métodos o usuário vem de authentication.getName()
 * (sessão), nunca de um campo do formulário (RS06).
 */
@Controller
public class ParticipanteController {

    private final InscricaoService inscricaoService;
    private final CertificadoService certificadoService;

    public ParticipanteController(InscricaoService inscricaoService, CertificadoService certificadoService) {
        this.inscricaoService = inscricaoService;
        this.certificadoService = certificadoService;
    }

    /** RF11 */
    @PostMapping("/inscricoes/atividade/{atividadeId}")
    public String inscrever(@PathVariable Long atividadeId, Authentication authentication,
                            RedirectAttributes redirect) {
        Inscricao inscricao = inscricaoService.inscrever(atividadeId, authentication.getName());
        redirect.addFlashAttribute("sucesso", inscricao.isNaListaDeEspera()
                ? "Você entrou na lista de espera de \"" + inscricao.getAtividade().getTitulo() + "\"."
                : "Inscrição confirmada em \"" + inscricao.getAtividade().getTitulo() + "\".");
        return "redirect:/eventos/" + inscricao.getAtividade().getEvento().getId();
    }

    /** RF12 */
    @PostMapping("/inscricoes/{id}/cancelar")
    public String cancelar(@PathVariable Long id, Authentication authentication, RedirectAttributes redirect) {
        Inscricao inscricao = inscricaoService.cancelar(id, authentication.getName());
        redirect.addFlashAttribute("sucesso",
                "Inscrição em \"" + inscricao.getAtividade().getTitulo() + "\" cancelada.");
        return "redirect:/minhas-inscricoes";
    }

    /** RF13 – tela 4 */
    @GetMapping("/minhas-inscricoes")
    public String minhasInscricoes(Authentication authentication, Model model) {
        List<Inscricao> inscricoes = inscricaoService.minhasInscricoes(authentication.getName());
        Map<?, List<Inscricao>> porEvento = inscricoes.stream().collect(Collectors.groupingBy(
                i -> i.getAtividade().getEvento(), LinkedHashMap::new, Collectors.toList()));
        model.addAttribute("inscricoesPorEvento", porEvento);
        return "participante/minhas-inscricoes";
    }

    /** RF14 – tela 5 */
    @GetMapping("/certificados/evento/{eventoId}")
    public String certificado(@PathVariable Long eventoId, Authentication authentication, Model model) {
        model.addAttribute("certificado", certificadoService.gerar(eventoId, authentication.getName()));
        return "participante/certificado";
    }

    /** EX03 */
    @GetMapping("/certificados/evento/{eventoId}/pdf")
    public ResponseEntity<byte[]> certificadoPdf(@PathVariable Long eventoId, Authentication authentication) {
        Certificado certificado = certificadoService.gerar(eventoId, authentication.getName());
        byte[] pdf = certificadoService.gerarPdf(certificado);
        String arquivo = "certificado-evento-" + eventoId + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(arquivo, StandardCharsets.UTF_8).build().toString())
                .body(pdf);
    }
}
