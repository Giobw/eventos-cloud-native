package cl.duoc.eventos.bff.repository;

import cl.duoc.eventos.bff.model.MensajeGuardado;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MensajeGuardadoRepository extends JpaRepository<MensajeGuardado, Long> {

    boolean existsByMessageId(String messageId);

    List<MensajeGuardado> findTop50ByOrderByIdDesc();
}
