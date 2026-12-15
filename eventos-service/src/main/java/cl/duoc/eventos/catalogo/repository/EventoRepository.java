package cl.duoc.eventos.catalogo.repository;

import cl.duoc.eventos.catalogo.model.Evento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EventoRepository extends JpaRepository<Evento, Long> {

    boolean existsByCodigo(String codigo);

    List<Evento> findAllByOrderByFechaAsc();

    /** Bloquea la fila mientras se descuentan entradas, para que dos compras simultáneas no vendan de más. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Evento e where e.id = :id")
    Optional<Evento> findByIdForUpdate(@Param("id") Long id);
}
