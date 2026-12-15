package cl.duoc.eventos.catalogo.controller;

import cl.duoc.eventos.catalogo.dto.CompraRequest;
import cl.duoc.eventos.catalogo.dto.CompraResponse;
import cl.duoc.eventos.catalogo.service.CompraService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Compras de entradas: devuelve el resumen (evento, cantidad, precio unitario y total). */
@RestController
@RequestMapping("/api/compras")
public class CompraController {

    private final CompraService service;

    public CompraController(CompraService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CompraResponse> comprar(@Valid @RequestBody CompraRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(CompraResponse.from(service.comprar(request)));
    }

    @GetMapping
    public List<CompraResponse> list(@RequestParam(required = false) String userId) {
        return service.list(userId).stream().map(CompraResponse::from).toList();
    }

    @GetMapping("/{id}")
    public CompraResponse get(@PathVariable Long id) {
        return CompraResponse.from(service.get(id));
    }

    /** Anula la compra y devuelve las entradas (compensación si falla la generación de tickets). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelar(@PathVariable Long id) {
        service.cancelar(id);
        return ResponseEntity.noContent().build();
    }
}
