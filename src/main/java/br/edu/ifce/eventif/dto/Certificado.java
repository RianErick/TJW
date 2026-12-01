package br.edu.ifce.eventif.dto;

import br.edu.ifce.eventif.domain.Atividade;
import br.edu.ifce.eventif.domain.Evento;

import java.time.LocalDate;
import java.util.List;

/** O certificado não é entidade: é montado a partir das inscrições com presença (RF14). */
public record Certificado(String nomeParticipante,
                          Evento evento,
                          List<Atividade> atividades,
                          int cargaHorariaTotal,
                          LocalDate emitidoEm) {
}
