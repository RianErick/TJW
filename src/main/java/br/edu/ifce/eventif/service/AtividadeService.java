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

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Service
public class AtividadeService {

    /** Janela do dia em que as sugestões de horário são feitas. */
    static final LocalTime PRIMEIRO_HORARIO = LocalTime.of(8, 0);
    static final LocalTime ULTIMO_HORARIO = LocalTime.of(22, 0);
    static final Duration DURACAO_PADRAO = Duration.ofHours(2);
    static final int VAGAS_PADRAO = 30;

    private final AtividadeRepository atividadeRepository;
    private final InscricaoRepository inscricaoRepository;
    private final EventoService eventoService;
    private final Clock clock;

    public AtividadeService(AtividadeRepository atividadeRepository,
                            InscricaoRepository inscricaoRepository,
                            EventoService eventoService,
                            Clock clock) {
        this.atividadeRepository = atividadeRepository;
        this.inscricaoRepository = inscricaoRepository;
        this.eventoService = eventoService;
        this.clock = clock;
    }

    /**
     * Pré-preenche o formulário de nova atividade com o próximo horário livre dentro do evento:
     * logo após a última atividade cadastrada (ou às 8h do primeiro dia), com 2 horas de duração,
     * nunca no passado e sem passar das 22h. Se o evento não tem mais espaço, os horários ficam vazios.
     */
    public AtividadeForm sugerirHorario(Evento evento) {
        AtividadeForm form = new AtividadeForm();
        form.setVagas(VAGAS_PADRAO);

        LocalDateTime agora = LocalDateTime.now(clock);
        LocalDateTime inicio = evento.getAtividades().stream()
                .map(Atividade::getFim)
                .max(Comparator.naturalOrder())
                .map(AtividadeService::proximaHoraCheia)
                .orElse(evento.getDataInicio().atTime(PRIMEIRO_HORARIO));
        if (inicio.isBefore(agora)) {
            inicio = proximaHoraCheia(agora);
        }
        if (inicio.toLocalDate().isBefore(evento.getDataInicio())) {
            inicio = evento.getDataInicio().atTime(PRIMEIRO_HORARIO);
        }
        inicio = dentroDoExpediente(inicio);

        if (inicio.toLocalDate().isAfter(evento.getDataFim())) {
            // Depois da última atividade não cabe mais nada: sugere o primeiro horário possível do evento.
            inicio = dentroDoExpediente(maisTarde(evento.getDataInicio().atTime(PRIMEIRO_HORARIO),
                    proximaHoraCheia(agora)));
            if (inicio.toLocalDate().isAfter(evento.getDataFim())) {
                return form; // evento já passou: sem sugestão
            }
        }
        form.setInicio(inicio);
        form.setFim(inicio.plus(DURACAO_PADRAO));
        form.setCargaHoraria((int) DURACAO_PADRAO.toHours());
        return form;
    }

    /** Antes das 8h vai para as 8h do mesmo dia; se terminaria depois das 22h, vai para as 8h do dia seguinte. */
    private static LocalDateTime dentroDoExpediente(LocalDateTime inicio) {
        if (inicio.toLocalTime().isBefore(PRIMEIRO_HORARIO)) {
            return inicio.toLocalDate().atTime(PRIMEIRO_HORARIO);
        }
        LocalDateTime limite = inicio.toLocalDate().atTime(ULTIMO_HORARIO);
        if (inicio.plus(DURACAO_PADRAO).isAfter(limite)) {
            return inicio.toLocalDate().plusDays(1).atTime(PRIMEIRO_HORARIO);
        }
        return inicio;
    }

    /** 10:00 continua 10:00; 10:20 vira 11:00. */
    static LocalDateTime proximaHoraCheia(LocalDateTime horario) {
        LocalDateTime hora = horario.truncatedTo(ChronoUnit.HOURS);
        return hora.equals(horario) ? hora : hora.plusHours(1);
    }

    private static LocalDateTime maisTarde(LocalDateTime a, LocalDateTime b) {
        return a.isAfter(b) ? a : b;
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
        exigirInicioFuturo(form.getInicio());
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
        if (!form.getInicio().equals(atividade.getInicio())) {
            exigirInicioFuturo(form.getInicio());
        }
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
        // A carga horária vai para o certificado: não pode passar da duração real da atividade.
        long minutos = Duration.between(form.getInicio(), form.getFim()).toMinutes();
        long horasMaximas = (minutos + 59) / 60;
        if (form.getCargaHoraria() != null && form.getCargaHoraria() > horasMaximas) {
            throw new RegraNegocioException("A carga horária (" + form.getCargaHoraria()
                    + "h) não pode passar da duração da atividade (" + horasMaximas + "h).");
        }
    }

    private void exigirInicioFuturo(LocalDateTime inicio) {
        if (inicio.isBefore(LocalDateTime.now(clock))) {
            throw new RegraNegocioException("O início da atividade não pode estar no passado.");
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
