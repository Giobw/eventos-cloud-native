package cl.duoc.eventos.bff.controller;

import cl.duoc.eventos.bff.client.DownstreamClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Catálogo de eventos (nombre, fecha y precio): el BFF lo pide al servicio de eventos. */
@RestController
@RequestMapping("/bff/eventos")
public class EventoBffController {

    private final DownstreamClient eventos;

    public EventoBffController(@Qualifier("eventosClient") DownstreamClient eventos) {
        this.eventos = eventos;
    }

    @GetMapping
    public ResponseEntity<byte[]> list() {
        return eventos.forward(HttpMethod.GET, "/api/eventos", new Object[0], null, null, null);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> get(@PathVariable Long id) {
        return eventos.forward(HttpMethod.GET, "/api/eventos/{id}", new Object[]{id}, null, null, null);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> create(@RequestBody byte[] body) {
        return eventos.forward(HttpMethod.POST, "/api/eventos", new Object[0], null, body,
                MediaType.APPLICATION_JSON);
    }
}
