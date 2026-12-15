package cl.duoc.eventos.catalogo.dto;

import cl.duoc.eventos.catalogo.model.Evento;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EventoResponse(Long id, String codigo, String nombre, LocalDateTime fecha, BigDecimal precio,
                             int entradasDisponibles) {

    public static EventoResponse from(Evento e) {
        return new EventoResponse(e.getId(), e.getCodigo(), e.getNombre(), e.getFecha(), e.getPrecio(),
                e.getEntradasDisponibles());
    }
}
