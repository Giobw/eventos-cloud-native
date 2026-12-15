package cl.duoc.eventos.bff.controller;

import cl.duoc.eventos.bff.dto.QueueDtos.ConsumeResult;
import cl.duoc.eventos.bff.dto.QueueDtos.ErrorMessages;
import cl.duoc.eventos.bff.dto.QueueDtos.QueueStatus;
import cl.duoc.eventos.bff.dto.QueueDtos.SavedMessage;
import cl.duoc.eventos.bff.messaging.MensajeConsumerService;
import cl.duoc.eventos.bff.repository.MensajeGuardadoRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Endpoints del consumidor y de administración de las colas (rol GESTOR). */
@RestController
@RequestMapping("/bff/queue")
public class QueueController {

    private final MensajeConsumerService consumer;
    private final MensajeGuardadoRepository repository;

    public QueueController(MensajeConsumerService consumer, MensajeGuardadoRepository repository) {
        this.consumer = consumer;
        this.repository = repository;
    }

    /** CONSUMIDOR: retira mensajes de la cola 1 y los guarda en la base relacional en la nube (tabla mensajes_cola). */
    @PostMapping("/consume")
    public ConsumeResult consume(@RequestParam(defaultValue = "10") int max) {
        return consumer.consume(Math.max(1, Math.min(max, 100)));
    }

    /** Cantidad de mensajes en la cola 1 y en la cola 2 (errores). */
    @GetMapping("/status")
    public QueueStatus status() {
        return consumer.status();
    }

    /** Mensajes con error almacenados en la cola 2 (no los retira). */
    @GetMapping("/errors")
    public ErrorMessages errors(@RequestParam(defaultValue = "10") int max) {
        return consumer.peekErrors(Math.max(1, Math.min(max, 100)));
    }

    /** Últimos mensajes guardados en la base de datos. */
    @GetMapping("/saved")
    public List<SavedMessage> saved() {
        return repository.findTop50ByOrderByIdDesc().stream().map(SavedMessage::from).toList();
    }
}
