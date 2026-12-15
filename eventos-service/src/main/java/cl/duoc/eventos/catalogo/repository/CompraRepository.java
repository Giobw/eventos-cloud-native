package cl.duoc.eventos.catalogo.repository;

import cl.duoc.eventos.catalogo.model.Compra;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompraRepository extends JpaRepository<Compra, Long> {

    List<Compra> findAllByOrderByIdDesc();

    List<Compra> findByUserIdOrderByIdDesc(String userId);
}
