package cl.duoc.eventos.catalogo.service;

import cl.duoc.eventos.catalogo.dto.CompraRequest;
import cl.duoc.eventos.catalogo.exception.ConflictException;
import cl.duoc.eventos.catalogo.exception.NotFoundException;
import cl.duoc.eventos.catalogo.model.Compra;
import cl.duoc.eventos.catalogo.model.Evento;
import cl.duoc.eventos.catalogo.repository.CompraRepository;
import cl.duoc.eventos.catalogo.repository.EventoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CompraService {

    private final CompraRepository compras;
    private final EventoRepository eventos;

    public CompraService(CompraRepository compras, EventoRepository eventos) {
        this.compras = compras;
        this.eventos = eventos;
    }

    /** Registra la compra y descuenta las entradas del evento (con la fila bloqueada). */
    @Transactional
    public Compra comprar(CompraRequest req) {
        Evento evento = eventos.findByIdForUpdate(req.eventoId())
                .orElseThrow(() -> new NotFoundException("No existe el evento con id " + req.eventoId()));
        if (evento.getEntradasDisponibles() < req.cantidad()) {
            throw new ConflictException("Solo quedan " + evento.getEntradasDisponibles()
                    + " entradas disponibles para " + evento.getNombre());
        }
        evento.setEntradasDisponibles(evento.getEntradasDisponibles() - req.cantidad());
        eventos.save(evento);
        return compras.save(new Compra(evento, req.userId(), req.userName(), req.cantidad()));
    }

    /** Anula una compra y devuelve las entradas al evento (la usa el BFF si falla la generación de tickets). */
    @Transactional
    public void cancelar(Long id) {
        Compra compra = get(id);
        eventos.findByIdForUpdate(compra.getEventoId()).ifPresent(evento -> {
            evento.setEntradasDisponibles(evento.getEntradasDisponibles() + compra.getCantidad());
            eventos.save(evento);
        });
        compras.delete(compra);
    }

    @Transactional(readOnly = true)
    public Compra get(Long id) {
        return compras.findById(id).orElseThrow(() -> new NotFoundException("No existe la compra con id " + id));
    }

    @Transactional(readOnly = true)
    public List<Compra> list(String userId) {
        return userId == null || userId.isBlank()
                ? compras.findAllByOrderByIdDesc()
                : compras.findByUserIdOrderByIdDesc(userId);
    }
}
