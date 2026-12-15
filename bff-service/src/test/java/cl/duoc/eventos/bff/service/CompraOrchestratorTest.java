package cl.duoc.eventos.bff.service;

import cl.duoc.eventos.bff.client.DownstreamClient;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraBffRequest;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraDto;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraResultado;
import cl.duoc.eventos.bff.dto.CompraDtos.TicketDto;
import cl.duoc.eventos.bff.exception.DownstreamException;
import cl.duoc.eventos.bff.messaging.MensajeCola;
import cl.duoc.eventos.bff.messaging.MensajePublisher;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.Jwt;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CompraOrchestratorTest {

    private final DownstreamClient eventos = mock(DownstreamClient.class);
    private final DownstreamClient tickets = mock(DownstreamClient.class);
    private final MensajePublisher publisher = mock(MensajePublisher.class);
    private final CompraOrchestrator orchestrator = new CompraOrchestrator(eventos, tickets, publisher);

    private final Jwt jwt = Jwt.withTokenValue("t").header("alg", "none")
            .claim("oid", "11111111-2222-3333-4444-555555555555").claim("name", "Ana Pérez").build();

    private static CompraDto compra(int cantidad) {
        return new CompraDto(7L, 1L, "EVT-001", "Concierto Rock", LocalDateTime.of(2027, 1, 15, 20, 0),
                cantidad, new BigDecimal("25000.00"), new BigDecimal("25000.00").multiply(BigDecimal.valueOf(cantidad)),
                "u", "n", LocalDateTime.now());
    }

    private static TicketDto ticket(long id) {
        return new TicketDto(id, "c" + id, "EVT-001", "Concierto Rock", "u", "n", "C7-" + id,
                new BigDecimal("25000.00"), "VENDIDO", "ticket.pdf", "EVT-001/u/ticket.pdf", true);
    }

    @Test
    void compraGeneraUnTicketPorEntradaYPublicaEnLaCola1() {
        when(eventos.call(eq(HttpMethod.POST), eq("/api/compras"), any(), eq(CompraDto.class))).thenReturn(compra(2));
        when(tickets.call(eq(HttpMethod.POST), eq("/api/tickets"), any(), eq(TicketDto.class)))
                .thenReturn(ticket(1), ticket(2));
        when(publisher.publish(any(MensajeCola.class))).thenReturn(MensajePublisher.Result.COLA_1);

        CompraResultado r = orchestrator.comprar(new CompraBffRequest(1L, 2, null, null), jwt);

        assertEquals(2, r.tickets().size());
        assertEquals(new BigDecimal("50000.00"), r.compra().total());
        assertEquals("COLA_1", r.cola());
        ArgumentCaptor<MensajeCola> msg = ArgumentCaptor.forClass(MensajeCola.class);
        verify(publisher).publish(msg.capture());
        assertEquals(MensajeCola.COMPRA_CREADA, msg.getValue().tipo());
        assertEquals(2, msg.getValue().ticketIds().size());
    }

    @Test
    void siFallaUnTicketSeDeshaceLaCompra() {
        when(eventos.call(eq(HttpMethod.POST), eq("/api/compras"), any(), eq(CompraDto.class))).thenReturn(compra(2));
        when(tickets.call(eq(HttpMethod.POST), eq("/api/tickets"), any(), eq(TicketDto.class)))
                .thenReturn(ticket(1))
                .thenThrow(new DownstreamException(502, "{\"title\":\"Error de almacenamiento\"}"));

        assertThrows(DownstreamException.class,
                () -> orchestrator.comprar(new CompraBffRequest(1L, 2, null, null), jwt));

        verify(tickets).call(HttpMethod.DELETE, "/api/tickets/{id}", null, Void.class, 1L);
        verify(eventos).call(HttpMethod.DELETE, "/api/compras/{id}", null, Void.class, 7L);
        verify(publisher, never()).publish(any());
    }

    @Test
    void sinUserIdUsaLosDatosDelToken() {
        assertEquals("11111111-2222-3333-4444-555555555555", CompraOrchestrator.userIdFrom(jwt));
        assertEquals("Ana Pérez", CompraOrchestrator.userNameFrom(jwt));
    }
}
