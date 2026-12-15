package cl.duoc.eventos.bff.messaging;

import cl.duoc.eventos.bff.config.RabbitConfig;
import cl.duoc.eventos.bff.dto.QueueDtos.ConsumeResult;
import cl.duoc.eventos.bff.model.MensajeGuardado;
import cl.duoc.eventos.bff.repository.MensajeGuardadoRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Envelope;
import com.rabbitmq.client.GetResponse;
import com.rabbitmq.client.AMQP;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.QueueInformation;
import org.springframework.amqp.rabbit.core.ChannelCallback;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MensajeConsumerServiceTest {

    private final ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final RabbitTemplate rabbit = mock(RabbitTemplate.class);
    private final RabbitAdmin admin = mock(RabbitAdmin.class);
    private final MensajeGuardadoRepository repository = mock(MensajeGuardadoRepository.class);
    private final Channel channel = mock(Channel.class);
    private final MensajeConsumerService service = new MensajeConsumerService(rabbit, admin, repository, mapper);

    private static final String VALID = """
            {"messageId":"m1","tipo":"COMPRA_CREADA","compraId":1,"ticketId":null,"ticketIds":[10,11],
             "eventId":"E1","eventName":"Concierto","userId":"U1","userName":"Ana","cantidad":2,
             "precioUnitario":15000,"total":30000,"detalle":"Compra","occurredAt":"2026-12-11T10:00:00"}""";

    private GetResponse msg(String body, long tag) {
        return new GetResponse(new Envelope(tag, false, "x", "k"), new AMQP.BasicProperties(),
                body.getBytes(StandardCharsets.UTF_8), 0);
    }

    @SuppressWarnings("unchecked")
    private void wireTemplate() {
        when(rabbit.execute(any(ChannelCallback.class))).thenAnswer(inv ->
                ((ChannelCallback<Object>) inv.getArgument(0)).doInRabbit(channel));
        QueueInformation info = new QueueInformation("q", 0, 0);
        when(admin.getQueueInfo(any())).thenReturn(info);
    }

    @Test
    void guardaEnLaBaseYHaceAckDeLosMensajesValidos() throws Exception {
        wireTemplate();
        when(channel.basicGet(eq(RabbitConfig.QUEUE_1), eq(false))).thenReturn(msg(VALID, 1), (GetResponse) null);
        when(repository.existsByMessageId("m1")).thenReturn(false);

        ConsumeResult result = service.consume(10);

        assertEquals(1, result.consumed());
        assertEquals(1, result.savedInDatabase());
        verify(repository).save(any(MensajeGuardado.class));
        verify(channel).basicAck(1, false);
        verify(channel, never()).basicNack(anyLong(), anyBoolean(), anyBoolean());
    }

    @Test
    void mensajeInvalidoSeRechazaSinReencolarParaQueVayaALaCola2() throws Exception {
        wireTemplate();
        when(channel.basicGet(eq(RabbitConfig.QUEUE_1), eq(false))).thenReturn(msg("no es json", 7), (GetResponse) null);

        ConsumeResult result = service.consume(10);

        assertEquals(1, result.sentToErrorQueue());
        verify(channel).basicNack(7, false, false);
        verify(repository, never()).save(any());
    }

    @Test
    void siFallaLaBaseElMensajeVaALaCola2() throws Exception {
        wireTemplate();
        when(channel.basicGet(eq(RabbitConfig.QUEUE_1), eq(false))).thenReturn(msg(VALID, 3), (GetResponse) null);
        when(repository.save(any())).thenThrow(new RuntimeException("Base de datos no disponible"));

        ConsumeResult result = service.consume(10);

        assertEquals(1, result.sentToErrorQueue());
        verify(channel).basicNack(3, false, false);
    }

    @Test
    void mensajeDuplicadoNoSeGuardaDosVeces() throws Exception {
        wireTemplate();
        when(channel.basicGet(eq(RabbitConfig.QUEUE_1), eq(false))).thenReturn(msg(VALID, 5), (GetResponse) null);
        when(repository.existsByMessageId("m1")).thenReturn(true);

        ConsumeResult result = service.consume(10);

        assertEquals(1, result.duplicates());
        verify(repository, never()).save(any());
        verify(channel, times(1)).basicAck(5, false);
    }
}
