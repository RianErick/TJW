package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.domain.Inscricao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    long countByAtividadeId(Long atividadeId);

    boolean existsByUsuarioIdAndAtividadeId(Long usuarioId, Long atividadeId);

    boolean existsByAtividadeEventoId(Long eventoId);

    List<Inscricao> findByUsuarioEmailIgnoreCaseOrderByAtividadeInicioAsc(String email);

    List<Inscricao> findByAtividadeIdOrderByUsuarioNomeAsc(Long atividadeId);

    List<Inscricao> findByAtividadeIdAndNaListaDeEsperaTrueOrderByDataHoraAscIdAsc(Long atividadeId);

    long countByAtividadeIdAndNaListaDeEsperaFalse(Long atividadeId);

    /** Inscrições com presença de um usuário em um evento (base do certificado). */
    List<Inscricao> findByUsuarioEmailIgnoreCaseAndAtividadeEventoIdAndPresenteTrueOrderByAtividadeInicioAsc(
            String email, Long eventoId);

    /**
     * EX02: existe inscrição do usuário em outra atividade cujo horário cruza com [inicio, fim)?
     * Dois intervalos se sobrepõem quando um começa antes de o outro terminar.
     */
    @Query("""
            select count(i) > 0 from Inscricao i
            where i.usuario.id = :usuarioId
              and i.atividade.id <> :atividadeId
              and i.atividade.inicio < :fim
              and i.atividade.fim > :inicio
              and i.naListaDeEspera = false
            """)
    boolean existeConflitoDeHorario(@Param("usuarioId") Long usuarioId,
                                    @Param("atividadeId") Long atividadeId,
                                    @Param("inicio") LocalDateTime inicio,
                                    @Param("fim") LocalDateTime fim);
}
