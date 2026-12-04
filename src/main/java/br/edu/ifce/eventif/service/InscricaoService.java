package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.Inscricao;
import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.exception.RecursoNaoEncontradoException;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final AtividadeRepository atividadeRepository;
    private final UsuarioService usuarioService;
    private final Clock clock;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            AtividadeRepository atividadeRepository,
                            UsuarioService usuarioService,
                            Clock clock) {
        this.inscricaoRepository = inscricaoRepository;
        this.atividadeRepository = atividadeRepository;
        this.usuarioService = usuarioService;
        this.clock = clock;
    }

    /**
     * RF11. O usuário vem da sessão (email do usuário autenticado), nunca do formulário (RS06).
     */
    @Transactional
    public Inscricao inscrever(Long atividadeId, String emailUsuario) {
        Usuario usuario = usuarioService.buscarPorEmail(emailUsuario);
        Atividade atividade = atividadeRepository.findByIdParaInscricao(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade não encontrada."));

        // RN03: só em evento PUBLICADO
        if (!atividade.getEvento().isPublicado()) {
            throw new RegraNegocioException("As inscrições só são aceitas em eventos publicados.");
        }
        if (!agora().isBefore(atividade.getInicio())) {
            throw new RegraNegocioException("A atividade \"" + atividade.getTitulo() + "\" já começou.");
        }
        // RN04: sem inscrição duplicada
        if (inscricaoRepository.existsByUsuarioIdAndAtividadeId(usuario.getId(), atividadeId)) {
            throw new RegraNegocioException("Você já está inscrito em \"" + atividade.getTitulo() + "\".");
        }
        // RN05: vagas esgotadas (a linha da atividade está travada, então a contagem é confiável)
        boolean listaDeEspera = inscricaoRepository.countByAtividadeIdAndNaListaDeEsperaFalse(atividadeId)
                >= atividade.getVagas();
        // EX02: sem horários sobrepostos
        if (inscricaoRepository.existeConflitoDeHorario(usuario.getId(), atividadeId,
                atividade.getInicio(), atividade.getFim())) {
            throw new RegraNegocioException("Você já tem inscrição em outra atividade no mesmo horário de \""
                    + atividade.getTitulo() + "\".");
        }

        Inscricao inscricao = new Inscricao(usuario, atividade);
        inscricao.setNaListaDeEspera(listaDeEspera);
        atividade.getInscricoes().add(inscricao);
        return inscricaoRepository.save(inscricao);
    }

    /** RF12 */
    @Transactional
    public Inscricao cancelar(Long inscricaoId, String emailUsuario) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição não encontrada."));
        // RS06: só o dono cancela
        if (!inscricao.getUsuario().getEmail().equalsIgnoreCase(emailUsuario)) {
            throw new AccessDeniedException("Esta inscrição pertence a outro participante.");
        }
        // RN06: só antes do início da atividade
        if (!agora().isBefore(inscricao.getAtividade().getInicio())) {
            throw new RegraNegocioException("A atividade já começou; a inscrição não pode mais ser cancelada.");
        }
        inscricao.getAtividade().getInscricoes().remove(inscricao);
        inscricaoRepository.delete(inscricao);
        if (!inscricao.isNaListaDeEspera()) {
            List<Inscricao> fila = inscricaoRepository
                    .findByAtividadeIdAndNaListaDeEsperaTrueOrderByDataHoraAscIdAsc(inscricao.getAtividade().getId());
            if (!fila.isEmpty()) {
                Inscricao promovida = fila.getFirst();
                promovida.setNaListaDeEspera(false);
                inscricao.getAtividade().getInscricoes().add(promovida);
                inscricaoRepository.save(promovida);
            }
        }
        return inscricao;
    }

    /** RF13 */
    @Transactional(readOnly = true)
    public List<Inscricao> minhasInscricoes(String emailUsuario) {
        return inscricaoRepository.findByUsuarioEmailIgnoreCaseOrderByAtividadeInicioAsc(emailUsuario);
    }

    /** Para a página do evento: id da atividade → inscrição do usuário. */
    @Transactional(readOnly = true)
    public Map<Long, Inscricao> inscricoesDoUsuarioNoEvento(String emailUsuario, Evento evento) {
        return minhasInscricoes(emailUsuario).stream()
                .filter(i -> i.getAtividade().getEvento().getId().equals(evento.getId()))
                .collect(Collectors.toMap(i -> i.getAtividade().getId(), Function.identity()));
    }

    private LocalDateTime agora() {
        return LocalDateTime.now(clock);
    }
}
