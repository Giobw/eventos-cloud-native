package cl.duoc.eventos.catalogo.service;

import cl.duoc.eventos.catalogo.dto.EventoRequest;
import cl.duoc.eventos.catalogo.exception.ConflictException;
import cl.duoc.eventos.catalogo.exception.NotFoundException;
import cl.duoc.eventos.catalogo.model.Evento;
import cl.duoc.eventos.catalogo.repository.EventoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EventoService {

    private final EventoRepository repository;

    public EventoService(EventoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Evento> list() {
        return repository.findAllByOrderByFechaAsc();
    }

    @Transactional(readOnly = true)
    public Evento get(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("No existe el evento con id " + id));
    }

    @Transactional
    public Evento create(EventoRequest req) {
        if (repository.existsByCodigo(req.codigo())) {
            throw new ConflictException("Ya existe un evento con el código " + req.codigo());
        }
        return repository.save(new Evento(req.codigo(), req.nombre(), req.fecha(), req.precio(),
                req.entradasDisponibles()));
    }
}
