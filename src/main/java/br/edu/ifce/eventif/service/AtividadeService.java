package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.Inscricao;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
public class AtividadeService {

    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final EventoService eventoService;

    public AtividadeService(AtividadeRepository atividadeRepository,
                            InscricaoRepository inscricaoRepository,
                            EventoService eventoService) {
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.eventoService = eventoService;
    }

    /** RS05: a atividade só é acessível ao organizador dono do evento. */
    @Transactional(readOnly = true)
    public Atividade buscarDoOrganizador(Long atividadeId, String emailOrganizador) {
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));
        if (!atividade.getEvento().pertenceA(emailOrganizador)) {
            throw new AccessDeniedException("Esta atividade pertence a outro organizador.");
        }
        return atividade;
    }

    /** RF07 */
    @Transactional
    public Atividade criar(Long eventoId, AtividadeForm form, String emailOrganizador) {
        Evento evento = eventoService.buscarDoOrganizador(eventoId, emailOrganizador);
        exigirEventoEditavel(evento);
        validarHorario(form, evento);
        Atividade atividade = new Atividade();
        atividade.setEvento(evento);
        preencher(atividade, form);
        evento.getAtividades().add(atividade);
        return atividadeRepository.save(atividade);
    }

    @Transactional
    public Atividade atualizar(Long atividadeId, AtividadeForm form, String emailOrganizador) {
        Atividade atividade = buscarDoOrganizador(atividadeId, emailOrganizador);
        exigirEventoEditavel(atividade.getEvento());
        validarHorario(form, atividade.getEvento());
        long inscritos = inscricaoRepository.countByAtividadeId(atividadeId);
        if (form.getVagas() < inscritos) {
            throw new RegraNegocioException("A atividade já tem " + inscritos
                    + " inscritos; o número de vagas não pode ser menor que isso.");
        }
        preencher(atividade, form);
        return atividade;
    }

    @Transactional
    public Long excluir(Long atividadeId, String emailOrganizador) {
        Atividade atividade = buscarDoOrganizador(atividadeId, emailOrganizador);
        exigirEventoEditavel(atividade.getEvento());
        if (inscricaoRepository.countByAtividadeId(atividadeId) > 0) {
            throw new RegraNegocioException("A atividade tem inscritos e não pode ser excluída.");
        }
        Evento evento = atividade.getEvento();
        evento.getAtividades().remove(atividade); // orphanRemoval apaga a linha
        return evento.getId();
    }

    /** RF08: lista de inscritos da atividade. */
    @Transactional(readOnly = true)
    public List<Inscricao> listarInscritos(Long atividadeId, String emailOrganizador) {
        buscarDoOrganizador(atividadeId, emailOrganizador);
        return inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId);
    }

    /**
     * RF08: grava a presença a partir dos checkboxes marcados.
     * Quem não veio marcado fica como ausente.
     */
    @Transactional
    public void registrarPresenca(Long atividadeId, Set<Long> inscricoesPresentes, String emailOrganizador) {
        Atividade atividade = buscarDoOrganizador(atividadeId, emailOrganizador);
        if (atividade.getEvento().isRascunho()) {
            throw new RegraNegocioException("Não é possível registrar presença em evento em rascunho.");
        }
        for (Inscricao inscricao : inscricaoRepository.findByAtividadeIdOrderByUsuarioNomeAsc(atividadeId)) {
            inscricao.setPresente(inscricoesPresentes.contains(inscricao.getId()));
        }
    }

    /** RN02: fim > início e dentro do período do evento. */
    void validarHorario(AtividadeForm form, Evento evento) {
        if (!form.getFim().isAfter(form.getInicio())) {
            throw new RegraNegocioException("O fim da atividade deve ser posterior ao início.");
        }
        if (form.getInicio().toLocalDate().isBefore(evento.getDataInicio())
                || form.getFim().toLocalDate().isAfter(evento.getDataFim())) {
            throw new RegraNegocioException("A atividade deve acontecer dentro do período do evento ("
                    + Formatos.data(evento.getDataInicio()) + " a " + Formatos.data(evento.getDataFim()) + ").");
        }
    }

    private void exigirEventoEditavel(Evento evento) {
        if (evento.isEncerrado()) {
            throw new RegraNegocioException("O evento está encerrado; as atividades não podem mais ser alteradas.");
        }
    }

    private void preencher(Atividade atividade, AtividadeForm form) {
        atividade.setTitulo(form.getTitulo().trim());
        atividade.setTipo(form.getTipo());
        atividade.setMinistrante(form.getMinistrante().trim());
        atividade.setInicio(form.getInicio());
        atividade.setFim(form.getFim());
        atividade.setCargaHoraria(form.getCargaHoraria());
        atividade.setVagas(form.getVagas());
    }
}
