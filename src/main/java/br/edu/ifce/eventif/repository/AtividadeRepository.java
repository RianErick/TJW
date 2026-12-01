package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.domain.Atividade;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AtividadeRepository extends JpaRepository<Atividade, Long> {

    /**
     * Trava a linha da atividade (SELECT ... FOR UPDATE) durante a inscrição.
     * Assim duas inscrições simultâneas na última vaga não passam juntas (RN05).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Atividade a where a.id = :id")
    Optional<Atividade> findByIdParaInscricao(@Param("id") Long id);
}
