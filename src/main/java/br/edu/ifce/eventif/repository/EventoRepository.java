package br.edu.ifce.eventif.repository;

import br.edu.ifce.eventif.domain.Evento;
import br.edu.ifce.eventif.domain.StatusEvento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    /** RT02: consulta derivada e paginada (página inicial). */
    Page<Evento> findByStatus(StatusEvento status, Pageable pageable);

    /** Página inicial com filtro por categoria. */
    Page<Evento> findByStatusAndCategoriaId(StatusEvento status, Long categoriaId, Pageable pageable);

    /** "Meus eventos" do organizador. */
    List<Evento> findByOrganizadorEmailIgnoreCaseOrderByDataInicioDesc(String email);

    boolean existsByCategoriaId(Long categoriaId);
}
