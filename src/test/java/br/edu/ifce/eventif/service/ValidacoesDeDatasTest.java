package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.Usuario;
import br.edu.ifce.eventif.dto.AtividadeForm;
import br.edu.ifce.eventif.dto.EventoForm;
import br.edu.ifce.eventif.exception.RegraNegocioException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Datas no passado e carga horária coerente com a duração. */
class ValidacoesDeDatasTest {

    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 0);
    private static final Clock RELOGIO = Clock.fixed(AGORA.atZone(ZoneId.systemDefault()).toInstant(),
            ZoneId.systemDefault());

    @Test
    @DisplayName("Evento novo não pode começar antes de hoje")
    void eventoNoPassado() {
        UsuarioService usuarios = mock(UsuarioService.class);
        when(usuarios.buscarPorEmail(anyString())).thenReturn(new Usuario("Maria", "m@ifce.edu.br", "x"));
        EventoService service = new EventoService(null, null, null, usuarios, RELOGIO);
        EventoForm form = new EventoForm();
        form.setDataInicio(LocalDate.of(2026, 11, 30));
        form.setDataFim(LocalDate.of(2026, 12, 2));

        assertThatThrownBy(() -> service.criar(form, "m@ifce.edu.br"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("passado");
    }

    @Test
    @DisplayName("Evento que começa hoje é aceito")
    void eventoHoje() {
        EventoService service = new EventoService(null, null, null, null, RELOGIO);

        assertThatCode(() -> service.exigirInicioFuturo(LocalDate.of(2026, 12, 1))).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("Carga horária não pode passar da duração da atividade")
    void cargaMaiorQueDuracao() {
        AtividadeService service = new AtividadeService(null, null, null, RELOGIO);
        AtividadeForm form = atividade(LocalDateTime.of(2026, 12, 10, 14, 0), LocalDateTime.of(2026, 12, 10, 16, 0), 5);

        assertThatThrownBy(() -> service.validarHorario(form, evento()))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("não pode passar da duração da atividade (2h)");
    }

    @Test
    @DisplayName("Duração quebrada arredonda para cima: 1h30 aceita até 2h de carga")
    void cargaArredondada() {
        AtividadeService service = new AtividadeService(null, null, null, RELOGIO);
        AtividadeForm form = atividade(LocalDateTime.of(2026, 12, 10, 14, 0), LocalDateTime.of(2026, 12, 10, 15, 30), 2);

        assertThatCode(() -> service.validarHorario(form, evento())).doesNotThrowAnyException();
    }

    private static Evento evento() {
        Evento evento = new Evento();
        evento.setDataInicio(LocalDate.of(2026, 12, 10));
        evento.setDataFim(LocalDate.of(2026, 12, 12));
        return evento;
    }

    private static AtividadeForm atividade(LocalDateTime inicio, LocalDateTime fim, int carga) {
        AtividadeForm form = new AtividadeForm();
        form.setInicio(inicio);
        form.setFim(fim);
        form.setCargaHoraria(carga);
        return form;
    }
}
