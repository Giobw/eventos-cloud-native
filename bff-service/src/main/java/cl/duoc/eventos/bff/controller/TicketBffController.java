package cl.duoc.eventos.bff.controller;

import cl.duoc.eventos.bff.client.DownstreamClient;
import cl.duoc.eventos.bff.dto.CompraDtos.TicketDto;
import cl.duoc.eventos.bff.messaging.MensajeCola;
import cl.duoc.eventos.bff.messaging.MensajePublisher;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Operaciones sobre tickets. El BFF las reenvía al servicio de tickets (con el mismo token) y, cuando un ticket se
 * modifica o se elimina, publica el mensaje correspondiente en la cola 1.
 */
@RestController
public class TicketBffController {

    private static final Logger log = LoggerFactory.getLogger(TicketBffController.class);

    private final DownstreamClient tickets;
    private final MensajePublisher publisher;
    private final ObjectMapper mapper;

    public TicketBffController(@Qualifier("ticketsClient") DownstreamClient tickets,
                               MensajePublisher publisher, ObjectMapper mapper) {
        this.tickets = tickets;
        this.publisher = publisher;
        this.mapper = mapper;
    }

    /** Historial de tickets (filtros opcionales: eventId, userId, status, from, to). */
    @GetMapping("/bff/tickets")
    public ResponseEntity<byte[]> history(@RequestParam Map<String, String> params) {
        MultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        params.forEach(query::add);
        return tickets.forward(HttpMethod.GET, "/api/tickets", new Object[0], query, null, null);
    }

    @GetMapping("/bff/tickets/{id}")
    public ResponseEntity<byte[]> get(@PathVariable Long id) {
        return tickets.forward(HttpMethod.GET, "/api/tickets/{id}", new Object[]{id}, null, null, null);
    }

    /** Sube (o vuelve a subir) el ticket a S3. */
    @PostMapping("/bff/tickets/{id}/upload")
    public ResponseEntity<byte[]> upload(@PathVariable Long id) {
        return tickets.forward(HttpMethod.POST, "/api/tickets/{id}/upload", new Object[]{id}, null, null, null);
    }

    // ----- Descargas (rol DESCARGA)

    @GetMapping("/bff/tickets/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Long id) {
        return tickets.forward(HttpMethod.GET, "/api/tickets/{id}/download", new Object[]{id}, null, null, null);
    }

    @GetMapping("/bff/tickets/user/{userId}/download")
    public ResponseEntity<byte[]> downloadByUser(@PathVariable String userId,
                                                 @RequestParam(required = false) String eventId) {
        MultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        if (eventId != null && !eventId.isBlank()) {
            query.add("eventId", eventId);
        }
        return tickets.forward(HttpMethod.GET, "/api/tickets/user/{userId}/download", new Object[]{userId},
                query, null, null);
    }

    @GetMapping("/bff/tickets/event/{eventId}/download")
    public ResponseEntity<byte[]> downloadByEvent(@PathVariable String eventId) {
        return tickets.forward(HttpMethod.GET, "/api/tickets/event/{eventId}/download", new Object[]{eventId},
                null, null, null);
    }

    // ----- Modificar y eliminar (generan mensaje en la cola 1)

    @PutMapping(value = "/bff/tickets/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> update(@PathVariable Long id, @RequestBody byte[] body) {
        ResponseEntity<byte[]> response = tickets.forward(HttpMethod.PUT, "/api/tickets/{id}", new Object[]{id},
                null, body, MediaType.APPLICATION_JSON);
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            try {
                TicketDto t = mapper.readValue(response.getBody(), TicketDto.class);
                publisher.publish(MensajeCola.ticket(MensajeCola.TICKET_MODIFICADO, t.id(), t.eventId(),
                        t.eventName(), t.userId(), t.userName(), t.price(),
                        "Ticket modificado: asiento " + t.seat() + ", estado " + t.status()));
            } catch (Exception e) {
                log.warn("No se pudo generar el mensaje del ticket modificado: {}", e.getMessage());
            }
        }
        return response;
    }

    @DeleteMapping("/bff/tickets/{id}")
    public ResponseEntity<byte[]> delete(@PathVariable Long id) {
        // Se lee el ticket antes de borrarlo para poder informar sus datos en el mensaje
        TicketDto antes = tickets.call(HttpMethod.GET, "/api/tickets/{id}", null, TicketDto.class, id);
        ResponseEntity<byte[]> response = tickets.forward(HttpMethod.DELETE, "/api/tickets/{id}",
                new Object[]{id}, null, null, null);
        if (response.getStatusCode().is2xxSuccessful() && antes != null) {
            publisher.publish(MensajeCola.ticket(MensajeCola.TICKET_ELIMINADO, antes.id(), antes.eventId(),
                    antes.eventName(), antes.userId(), antes.userName(), antes.price(),
                    "Ticket eliminado (S3, EFS y metadatos)"));
        }
        return response;
    }

    // ----- Estadísticas

    @GetMapping("/bff/eventos/{eventId}/stats")
    public ResponseEntity<byte[]> stats(@PathVariable String eventId) {
        return tickets.forward(HttpMethod.GET, "/api/events/{eventId}/stats", new Object[]{eventId},
                null, null, null);
    }

}
