package cl.duoc.eventos.catalogo.controller;

import cl.duoc.eventos.catalogo.dto.EventoRequest;
import cl.duoc.eventos.catalogo.dto.EventoResponse;
import cl.duoc.eventos.catalogo.service.EventoService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Catálogo de eventos: se muestran y se agregan eventos con nombre, fecha y precio. */
@RestController
@RequestMapping("/api/eventos")
public class EventoController {

    private final EventoService service;

    public EventoController(EventoService service) {
        this.service = service;
    }

    @GetMapping
    public List<EventoResponse> list() {
        return service.list().stream().map(EventoResponse::from).toList();
    }

    @GetMapping("/{id}")
    public EventoResponse get(@PathVariable Long id) {
        return EventoResponse.from(service.get(id));
    }

    @PostMapping
    public ResponseEntity<EventoResponse> create(@Valid @RequestBody EventoRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(EventoResponse.from(service.create(request)));
    }
}
