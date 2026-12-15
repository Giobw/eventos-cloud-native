package cl.duoc.eventos.bff;

import cl.duoc.eventos.bff.messaging.MensajeConsumerService;
import cl.duoc.eventos.bff.messaging.MensajePublisher;
import cl.duoc.eventos.bff.service.CompraOrchestrator;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Arranca el contexto completo (sin broker real) para detectar errores de cableado de beans. */
@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:bffwiring"})
class ContextWiringTest {

    @Autowired
    MensajeConsumerService consumer;

    @Autowired
    MensajePublisher publisher;

    @Autowired
    CompraOrchestrator orchestrator;

    @Autowired
    RabbitAdmin admin;

    @Test
    void elContextoArrancaConProductorConsumidorYOrquestador() {
        assertNotNull(consumer);
        assertNotNull(publisher);
        assertNotNull(orchestrator);
        assertNotNull(admin);
    }
}
