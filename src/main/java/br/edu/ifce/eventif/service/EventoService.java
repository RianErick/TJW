package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.StatusEvento;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class EventoService {

    public static final int EVENTOS_POR_PAGINA = 6;

    private final EventoRepository eventoRepository;
    private final InscricaoRepository inscricaoRepository;
    private final CategoriaService categoriaService;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public EventoService(EventoRepository eventoRepository,
                         InscricaoRepository inscricaoRepository,
                         CategoriaService categoriaService,
                         UsuarioService usuarioService,
                         Clock clock) {
        this.eventoRepository = eventoRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.categoriaService = categoriaService;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    // ---------- Área pública ----------

    /** RF09: eventos PUBLICADOS, paginados, com filtro opcional por categoria. */
    @Transactional(readOnly = true)
    public Page<Evento> listarPublicados(Long categoriaId, int pagina) {
        Pageable pageable = PageRequest.of(Math.max(pagina, 0), EVENTOS_POR_PAGINA,
                Sort.by("dataInicio").ascending().and(Sort.by("titulo")));
        if (categoriaId == null) {
            return eventoRepository.findByStatus(StatusEvento.PUBLICADO, pageable);
        }
        return eventoRepository.findByStatusAndCategoriaId(StatusEvento.PUBLICADO, categoriaId, pageable);
    }

    /** RF10: rascunhos não aparecem para o público. */
    @Transactional(readOnly = true)
    public Evento buscarVisivel(Long id) {
        Evento evento = buscar(id);
        if (evento.isRascunho()) {
            throw new RecursoNaoEncontradoException("Evento não encontrado.");
        }
        return evento;
    }

    // ---------- Área do organizador ----------

    @Transactional(readOnly = true)
    public List<Evento> listarDoOrganizador(String emailOrganizador) {
        return eventoRepository.findByOrganizadorEmailIgnoreCaseOrderByDataInicioDesc(emailOrganizador);
    }

    /**
     * RS05: o organizador só acessa os próprios eventos.
     * AccessDeniedException é tratada pelo Spring Security e vira HTTP 403.
     */
    @Transactional(readOnly = true)
    public Evento buscarDoOrganizador(Long id, String emailOrganizador) {
        Evento evento = buscar(id);
        if (!evento.pertenceA(emailOrganizador)) {
            throw new AccessDeniedException("Este evento pertence a outro organizador.");
        }
        return evento;
    }

    /** RF05: o evento nasce em RASCUNHO. */
    @Transactional
    public Evento criar(EventoForm form, String emailOrganizador) {
        validarDatas(form);
        exigirInicioFuturo(form.getDataInicio());
        Evento evento = new Evento();
        preencher(evento, form);
        evento.setStatus(StatusEvento.RASCUNHO);
        evento.setOrganizador(usuarioService.buscarPorEmail(emailOrganizador));
        return eventoRepository.save(evento);
    }

    @Transactional
    public Evento atualizar(Long id, EventoForm form, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(id, emailOrganizador);
        if (evento.isEncerrado()) {
            throw new RegraNegocioException("Eventos encerrados não podem ser editados.");
        }
        validarDatas(form);
        if (!form.getDataInicio().equals(evento.getDataInicio())) {
            exigirInicioFuturo(form.getDataInicio());
        }
        // RN02: as atividades já cadastradas precisam continuar dentro do novo período
        for (Atividade atividade : evento.getAtividades()) {
            if (atividade.getInicio().toLocalDate().isBefore(form.getDataInicio())
                    || atividade.getFim().toLocalDate().isAfter(form.getDataFim())) {
                throw new RegraNegocioException("A atividade \"" + atividade.getTitulo()
                        + "\" ficaria fora do novo período do evento. Ajuste a atividade antes.");
            }
        }
        preencher(evento, form);
        return evento;
    }

    @Transactional
    public void excluir(Long id, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(id, emailOrganizador);
        if (inscricaoRepository.existsByAtividadeEventoId(id)) {
            throw new RegraNegocioException("O evento já tem inscrições e não pode ser excluído. Encerre-o.");
        }
        eventoRepository.delete(evento);
    }

    /** RF06: publicar (RASCUNHO → PUBLICADO). */
    @Transactional
    public Evento publicar(Long id, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(id, emailOrganizador);
        if (!evento.isRascunho()) {
            throw new RegraNegocioException("Só eventos em rascunho podem ser publicados.");
        }
        if (evento.getAtividades().isEmpty()) {
            throw new RegraNegocioException("Cadastre ao menos uma atividade antes de publicar o evento.");
        }
        evento.setStatus(StatusEvento.PUBLICADO);
        return evento;
    }

    /** RF06: encerrar (PUBLICADO → ENCERRADO); libera os certificados. */
    @Transactional
    public Evento encerrar(Long id, String emailOrganizador) {
        Evento evento = buscarDoOrganizador(id, emailOrganizador);
        if (!evento.isPublicado()) {
            throw new RegraNegocioException("Só eventos publicados podem ser encerrados.");
        }
        evento.setStatus(StatusEvento.ENCERRADO);
        return evento;
    }

    /** RN02: dataFim ≥ dataInicio. */
    void validarDatas(EventoForm form) {
        if (form.getDataFim().isBefore(form.getDataInicio())) {
            throw new RegraNegocioException("A data de fim deve ser igual ou posterior à data de início.");
        }
    }

    /** Um evento novo (ou remarcado) não pode começar antes de hoje. */
    void exigirInicioFuturo(LocalDate dataInicio) {
        if (dataInicio.isBefore(LocalDate.now(clock))) {
            throw new RegraNegocioException("A data de início não pode estar no passado.");
        }
    }

    private Evento buscar(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado."));
    }

    private void preencher(Evento evento, EventoForm form) {
        evento.setTitulo(form.getTitulo().trim());
        evento.setDescricao(form.getDescricao().trim());
        evento.setLocal(form.getLocal().trim());
        evento.setDataInicio(form.getDataInicio());
        evento.setDataFim(form.getDataFim());
        evento.setCategoria(categoriaService.buscar(form.getCategoriaId()));
    }
}
