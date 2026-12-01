package br.edu.ifce.eventif.service;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.dto.AtividadeForm;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.*;

import static org.assertj.core.api.Assertions.assertThat;

/** Sugestão do próximo horário livre ao criar uma atividade. */
class SugestaoHorarioTest {

    /** "Agora" fixo: terça, 01/12/2026 às 10:20. */
    private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 1, 10, 20);

    private final AtividadeService service = new AtividadeService(null, null, null,
            Clock.fixed(AGORA.atZone(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault()));

    private static Evento evento(LocalDate inicio, LocalDate fim) {
        Evento evento = new Evento();
        evento.setDataInicio(inicio);
        evento.setDataFim(fim);
        return evento;
    }

    private static void atividade(Evento evento, LocalDateTime inicio, LocalDateTime fim) {
        Atividade atividade = new Atividade();
        atividade.setInicio(inicio);
        atividade.setFim(fim);
        evento.getAtividades().add(atividade);
    }

    @Test
    @DisplayName("Evento sem atividades: 8h às 10h do primeiro dia")
    void primeiroDiaAsOito() {
        AtividadeForm form = service.sugerirHorario(evento(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12)));

        assertThat(form.getInicio()).isEqualTo(LocalDateTime.of(2026, 12, 10, 8, 0));
        assertThat(form.getFim()).isEqualTo(LocalDateTime.of(2026, 12, 10, 10, 0));
        assertThat(form.getCargaHoraria()).isEqualTo(2);
        assertThat(form.getVagas()).isEqualTo(30);
    }

    @Test
    @DisplayName("Com atividades: logo depois da última, arredondando para a hora cheia")
    void depoisDaUltimaAtividade() {
        Evento evento = evento(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12));
        atividade(evento, LocalDateTime.of(2026, 12, 10, 8, 0), LocalDateTime.of(2026, 12, 10, 9, 30));
        atividade(evento, LocalDateTime.of(2026, 12, 10, 14, 0), LocalDateTime.of(2026, 12, 10, 16, 0));

        AtividadeForm form = service.sugerirHorario(evento);

        assertThat(form.getInicio()).isEqualTo(LocalDateTime.of(2026, 12, 10, 16, 0));
        assertThat(form.getFim()).isEqualTo(LocalDateTime.of(2026, 12, 10, 18, 0));
    }

    @Test
    @DisplayName("Se terminaria depois das 22h, passa para as 8h do dia seguinte")
    void viraODia() {
        Evento evento = evento(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 12));
        atividade(evento, LocalDateTime.of(2026, 12, 10, 19, 0), LocalDateTime.of(2026, 12, 10, 21, 15));

        assertThat(service.sugerirHorario(evento).getInicio()).isEqualTo(LocalDateTime.of(2026, 12, 11, 8, 0));
    }

    @Test
    @DisplayName("Evento que já começou hoje: próxima hora cheia, nunca no passado")
    void nuncaNoPassado() {
        AtividadeForm form = service.sugerirHorario(evento(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2)));

        assertThat(form.getInicio()).isEqualTo(LocalDateTime.of(2026, 12, 1, 11, 0));
    }

    @Test
    @DisplayName("Último dia lotado: volta para o primeiro horário possível do evento")
    void semEspacoDepoisDaUltima() {
        Evento evento = evento(LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10));
        atividade(evento, LocalDateTime.of(2026, 12, 10, 18, 0), LocalDateTime.of(2026, 12, 10, 21, 0));

        assertThat(service.sugerirHorario(evento).getInicio()).isEqualTo(LocalDateTime.of(2026, 12, 10, 8, 0));
    }

    @Test
    @DisplayName("Evento que já terminou: sem sugestão")
    void eventoPassado() {
        AtividadeForm form = service.sugerirHorario(evento(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 21)));

        assertThat(form.getInicio()).isNull();
        assertThat(form.getFim()).isNull();
    }

    @Test
    @DisplayName("Hora cheia: 10:00 continua, 10:20 vira 11:00")
    void horaCheia() {
        assertThat(AtividadeService.proximaHoraCheia(LocalDateTime.of(2026, 12, 1, 10, 0)))
                .isEqualTo(LocalDateTime.of(2026, 12, 1, 10, 0));
        assertThat(AtividadeService.proximaHoraCheia(LocalDateTime.of(2026, 12, 1, 10, 20)))
                .isEqualTo(LocalDateTime.of(2026, 12, 1, 11, 0));
    }
}
