package cl.duoc.eventos.bff.controller;

import cl.duoc.eventos.bff.client.DownstreamClient;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraBffRequest;
import cl.duoc.eventos.bff.dto.CompraDtos.CompraResultado;
import cl.duoc.eventos.bff.service.CompraOrchestrator;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Compras. POST /bff/compras es el endpoint PRODUCTOR de la cola: registra la compra, genera los tickets y deja el
 * mensaje en la cola 1 (la respuesta indica en qué cola quedó y trae la cabecera X-Queue-Result).
 */
@RestController
@RequestMapping("/bff/compras")
public class CompraBffController {

    private final CompraOrchestrator orchestrator;
    private final DownstreamClient eventos;

    public CompraBffController(CompraOrchestrator orchestrator,
                               @Qualifier("eventosClient") DownstreamClient eventos) {
        this.orchestrator = orchestrator;
        this.eventos = eventos;
    }

    @PostMapping
    public ResponseEntity<CompraResultado> comprar(@Valid @RequestBody CompraBffRequest request,
                                                   @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.status(HttpStatus.CREATED).body(orchestrator.comprar(request, jwt));
    }

    @GetMapping
    public ResponseEntity<byte[]> list(@RequestParam(required = false) String userId) {
        MultiValueMap<String, String> query = new LinkedMultiValueMap<>();
        if (userId != null && !userId.isBlank()) {
            query.add("userId", userId);
        }
        return eventos.forward(HttpMethod.GET, "/api/compras", new Object[0], query, null, null);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> get(@PathVariable Long id) {
        return eventos.forward(HttpMethod.GET, "/api/compras/{id}", new Object[]{id}, null, null, null);
    }
}
