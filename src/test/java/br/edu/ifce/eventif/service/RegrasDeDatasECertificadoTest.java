package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.StatusEvento;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import br.edu.ifce.eventif.repository.EventoRepository;
import br.edu.ifce.eventif.repository.InscricaoRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** EX04: RN02 (datas) e RN07 (certificado). */
class RegrasDeDatasECertificadoTest {

    private final EventoService eventoService = new EventoService(null, null, null, null, Clock.systemDefaultZone());
    private final AtividadeService atividadeService = new AtividadeService(null, null, null, Clock.systemDefaultZone());

    @Test
    @DisplayName("RN02: evento com dataFim antes de dataInicio é rejeitado")
    void rn02EventoComDatasInvertidas() {
        EventoForm form = new EventoForm();
        form.setDataInicio(LocalDate.of(2026, 12, 10));
        form.setDataFim(LocalDate.of(2026, 12, 9));

        assertThatThrownBy(() -> eventoService.validarDatas(form))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    @DisplayName("RN02: evento de um dia só (dataFim = dataInicio) é aceito")
    void rn02EventoDeUmDia() {
        EventoForm form = new EventoForm();
        form.setDataInicio(LocalDate.of(2026, 12, 10));
        form.setDataFim(LocalDate.of(2026, 12, 10));

        assertThatCode(() -> eventoService.validarDatas(form)).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("RN02: atividade precisa terminar depois de começar")
    void rn02AtividadeComFimAntesDoInicio() {
        AtividadeForm form = atividade(LocalDateTime.of(2026, 12, 10, 14, 0), LocalDateTime.of(2026, 12, 10, 14, 0));

        assertThatThrownBy(() -> atividadeService.validarHorario(form, evento()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("posterior ao início");
    }

    @Test
    @DisplayName("RN02: atividade fora do período do evento é rejeitada")
    void rn02AtividadeForaDoPeriodo() {
        AtividadeForm form = atividade(LocalDateTime.of(2026, 12, 13, 9, 0), LocalDateTime.of(2026, 12, 13, 11, 0));

        assertThatThrownBy(() -> atividadeService.validarHorario(form, evento()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("dentro do período");
    }

    @Test
    @DisplayName("RN07: sem certificado para evento que não foi encerrado")
    void rn07EventoNaoEncerrado() {
        EventoRepository eventos = mock(EventoRepository.class);
        Evento evento = evento();
        evento.setStatus(StatusEvento.PUBLICADO);
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        CertificadoService service = new CertificadoService(eventos, mock(InscricaoRepository.class), null,
                Clock.systemDefaultZone());

        assertThatThrownBy(() -> service.gerar(1L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("encerrado");
    }

    @Test
    @DisplayName("RN07: sem certificado para quem não teve presença")
    void rn07SemPresenca() {
        EventoRepository eventos = mock(EventoRepository.class);
        InscricaoRepository inscricoes = mock(InscricaoRepository.class);
        Evento evento = evento();
        evento.setStatus(StatusEvento.ENCERRADO);
        when(eventos.findById(1L)).thenReturn(Optional.of(evento));
        when(inscricoes.findByUsuarioEmailIgnoreCaseAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
                "joao@teste.com", 1L)).thenReturn(List.of());
        CertificadoService service = new CertificadoService(eventos, inscricoes, null, Clock.systemDefaultZone());

        assertThatThrownBy(() -> service.gerar(1L, "joao@teste.com"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("presença");
    }

    private static Evento evento() {
        Evento evento = new Evento();
        evento.setTitulo("Semana de Computação");
        evento.setDataInicio(LocalDate.of(2026, 12, 10));
        evento.setDataFim(LocalDate.of(2026, 12, 12));
        return evento;
    }

    private static AtividadeForm atividade(LocalDateTime inicio, LocalDateTime fim) {
        AtividadeForm form = new AtividadeForm();
        form.setInicio(inicio);
        form.setFim(fim);
        return form;
    }
}
