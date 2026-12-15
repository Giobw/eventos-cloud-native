package cl.duoc.eventos.bff.service;

import cl.duoc.eventos.bff.client.DownstreamClient;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraBffRequest;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraDto;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraRequestDto;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraResultado;
import cl.duoc.eventos.bff.dto.CompraDtos.TicketDto;
import cl.duoc.eventos.bff.dto.CompraDtos.TicketRequestDto;
import cl.duoc.eventos.bff.messaging.MensajeCola;
import cl.duoc.eventos.bff.messaging.MensajePublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Orquesta una compra completa:
 *  1) servicio de eventos: registra la compra (cantidad, precio unitario, total) y descuenta las entradas;
 *  2) servicio de tickets: genera un ticket (PDF en EFS + S3) por cada entrada;
 *  3) cola 1 de RabbitMQ: publica el mensaje de la compra (si falla el envío, va a la cola 2).
 * Si falla la generación de tickets se deshace lo hecho (tickets creados y compra), para no dejar datos a medias.
 */
@Service
public class CompraOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(CompraOrchestrator.class);

    private final DownstreamClient eventos;
    private final DownstreamClient tickets;
    private final MensajePublisher publisher;

    public CompraOrchestrator(@Qualifier("eventosClient") DownstreamClient eventos,
                              @Qualifier("ticketsClient") DownstreamClient tickets,
                              MensajePublisher publisher) {
        this.eventos = eventos;
        this.tickets = tickets;
        this.publisher = publisher;
    }

    public CompraResultado comprar(CompraBffRequest req, Jwt jwt) {
        String userId = req.userId() != null && !req.userId().isBlank() ? req.userId() : userIdFrom(jwt);
        String userName = req.userName() != null && !req.userName().isBlank() ? req.userName() : userNameFrom(jwt);

        // 1) Compra: resumen con cantidad, precio unitario y total
        CompraDto compra = eventos.call(HttpMethod.POST, "/api/compras",
                new CompraRequestDto(req.eventoId(), req.cantidad(), userId, userName), CompraDto.class);

        // 2) Un ticket por entrada
        List<TicketDto> creados = new ArrayList<>();
        try {
            for (int i = 1; i <= compra.cantidad(); i++) {
                TicketRequestDto ticketReq = new TicketRequestDto(compra.eventoCodigo(), compra.eventoNombre(),
                        userId, userName, "C" + compra.id() + "-" + i, compra.precioUnitario(), "VENDIDO");
                creados.add(tickets.call(HttpMethod.POST, "/api/tickets", ticketReq, TicketDto.class));
            }
        } catch (RuntimeException e) {
            deshacer(compra, creados);
            throw e;
        }

        // 3) Mensaje a la cola 1 (o a la cola 2 si falla el envío)
        List<Long> ids = creados.stream().map(TicketDto::id).toList();
        MensajePublisher.Result cola = publisher.publish(MensajeCola.compra(compra.id(), ids,
                compra.eventoCodigo(), compra.eventoNombre(), userId, userName, compra.cantidad(),
                compra.precioUnitario(), compra.total()));

        return new CompraResultado(compra, creados, cola.name());
    }

    /** Compensación: elimina los tickets ya creados y anula la compra (devuelve las entradas al evento). */
    private void deshacer(CompraDto compra, List<TicketDto> creados) {
        for (TicketDto t : creados) {
            try {
                tickets.call(HttpMethod.DELETE, "/api/tickets/{id}", null, Void.class, t.id());
            } catch (RuntimeException ex) {
                log.warn("No se pudo eliminar el ticket {} al deshacer la compra: {}", t.id(), ex.getMessage());
            }
        }
        try {
            eventos.call(HttpMethod.DELETE, "/api/compras/{id}", null, Void.class, compra.id());
        } catch (RuntimeException ex) {
            log.warn("No se pudo anular la compra {}: {}", compra.id(), ex.getMessage());
        }
    }

    static String userIdFrom(Jwt jwt) {
        String raw = firstNonBlank(jwt.getClaimAsString("oid"), jwt.getSubject(), "usuario");
        String clean = raw.replaceAll("[^A-Za-z0-9_-]", "-");
        return clean.length() > 50 ? clean.substring(0, 50) : clean;
    }

    static String userNameFrom(Jwt jwt) {
        String raw = firstNonBlank(jwt.getClaimAsString("name"), jwt.getClaimAsString("preferred_username"),
                jwt.getClaimAsString("azp"), jwt.getClaimAsString("appid"), "usuario");
        return raw.length() > 120 ? raw.substring(0, 120) : raw;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v;
            }
        }
        return "usuario";
    }
}
