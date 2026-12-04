package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.*;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.AtividadeRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.*;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** EX04: testes unitários das regras de inscrição (RN03, RN04, RN05, RN06, EX02 e RS06). */
@ExtendWith(MockitoExtension.class)
class InscricaoServiceTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);

    @Mock InscricaoRepository inscricaoRepository;
    @Mock AtividadeRepository atividadeRepository;
    @Mock UsuarioService usuarioService;

    InscricaoService service;
    Usuario joao;
    Atividade atividade;

    @BeforeEach
    void setUp() {
        Clock relogio = Clock.fixed(AGORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        service = new InscricaoService(inscricaoRepository, atividadeRepository, usuarioService, relogio);

        joao = new Usuario("João", "joao@teste.com", "hash");
        ReflectionTestUtils.setField(joao, "id", 1L);

        Evento evento = new Evento();
        evento.setStatus(StatusEvento.PUBLICADO);
        atividade = new Atividade();
        ReflectionTestUtils.setField(atividade, "id", 10L);
        atividade.setTitulo("Spring Boot");
        atividade.setEvento(evento);
        atividade.setInicio(AGORA.plusDays(2));
        atividade.setFim(AGORA.plusDays(2).plusHours(4));
        atividade.setVagas(2);
        atividade.setCargaHoraria(4);
    }

    private void prepararInscricao() {
        when(usuarioService.buscarPorEmail("joao@teste.com")).thenReturn(joao);
        when(atividadeRepository.findByIdParaInscricao(10L)).thenReturn(Optional.of(atividade));
    }

    @Test
    @DisplayName("Inscrição válida é salva")
    void inscreveComSucesso() {
        prepararInscricao();
        when(inscricaoRepository.save(any(Inscricao.class))).thenAnswer(inv -> inv.getArgument(0));

        Inscricao inscricao = service.inscrever(10L, "joao@teste.com");

        assertThat(inscricao.getUsuario()).isEqualTo(joao);
        assertThat(inscricao.getAtividade()).isEqualTo(atividade);
        assertThat(inscricao.isPresente()).isFalse();
    }

    @Test
    @DisplayName("RN03: não aceita inscrição em evento que não está PUBLICADO")
    void rn03EventoNaoPublicado() {
        prepararInscricao();
        atividade.getEvento().setStatus(StatusEvento.RASCUNHO);

        assertThatThrownBy(() -> service.inscrever(10L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("eventos publicados");
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("RN04: não aceita inscrição duplicada")
    void rn04InscricaoDuplicada() {
        prepararInscricao();
        when(inscricaoRepository.existsByUsuarioIdAndAtividadeId(1L, 10L)).thenReturn(true);

        assertThatThrownBy(() -> service.inscrever(10L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já está inscrito");
        verify(inscricaoRepository, never()).save(any());
    }

    @Test
    @DisplayName("EX01: vagas cheias colocam o participante na fila")
    void ex01InscricaoNaListaDeEspera() {
        prepararInscricao();
        when(inscricaoRepository.countByAtividadeIdAndNaListaDeEsperaFalse(10L)).thenReturn(2L);
        when(inscricaoRepository.save(any(Inscricao.class))).thenAnswer(inv -> inv.getArgument(0));

        Inscricao inscricao = service.inscrever(10L, "joao@teste.com");

        assertThat(inscricao.isNaListaDeEspera()).isTrue();
    }

    @Test
    @DisplayName("EX02: não aceita inscrição em atividades com horários sobrepostos")
    void ex02ConflitoDeHorario() {
        prepararInscricao();
        when(inscricaoRepository.existeConflitoDeHorario(1L, 10L, atividade.getInicio(), atividade.getFim()))
                .thenReturn(true);

        assertThatThrownBy(() -> service.inscrever(10L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("mesmo horário");
    }

    @Test
    @DisplayName("EX01: cancelar inscrição promove a primeira pessoa da fila")
    void ex01CancelamentoPromoveFila() {
        Inscricao inscricao = new Inscricao(joao, atividade);
        Usuario ana = new Usuario("Ana", "ana@teste.com", "hash");
        Inscricao espera = new Inscricao(ana, atividade);
        espera.setNaListaDeEspera(true);
        atividade.getInscricoes().addAll(java.util.List.of(inscricao, espera));
        when(inscricaoRepository.findById(5L)).thenReturn(Optional.of(inscricao));
        when(inscricaoRepository.findByAtividadeIdAndNaListaDeEsperaTrueOrderByDataHoraAscIdAsc(10L))
                .thenReturn(java.util.List.of(espera));

        service.cancelar(5L, "joao@teste.com");

        assertThat(espera.isNaListaDeEspera()).isFalse();
        verify(inscricaoRepository).save(espera);
    }

    @Test
    @DisplayName("RN06: cancelamento só antes do início da atividade")
    void rn06CancelamentoDepoisDoInicio() {
        atividade.setInicio(AGORA.minusMinutes(30));
        Inscricao inscricao = new Inscricao(joao, atividade);
        when(inscricaoRepository.findById(5L)).thenReturn(Optional.of(inscricao));

        assertThatThrownBy(() -> service.cancelar(5L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já começou");
        verify(inscricaoRepository, never()).delete(any());
    }

    @Test
    @DisplayName("RN06: cancelamento antes do início é permitido")
    void rn06CancelamentoAntesDoInicio() {
        Inscricao inscricao = new Inscricao(joao, atividade);
        atividade.getInscricoes().add(inscricao);
        when(inscricaoRepository.findById(5L)).thenReturn(Optional.of(inscricao));

        service.cancelar(5L, "joao@teste.com");

        verify(inscricaoRepository).delete(inscricao);
        assertThat(atividade.getInscricoes()).isEmpty();
    }

    @Test
    @DisplayName("RS06: participante não cancela inscrição de outra pessoa")
    void rs06CancelarInscricaoDeOutro() {
        Inscricao inscricao = new Inscricao(joao, atividade);
        when(inscricaoRepository.findById(5L)).thenReturn(Optional.of(inscricao));

        assertThatThrownBy(() -> service.cancelar(5L, "outra@teste.com"))
                .isInstanceOf(AccessDeniedException.class);
        verify(inscricaoRepository, never()).delete(any());
    }
}
