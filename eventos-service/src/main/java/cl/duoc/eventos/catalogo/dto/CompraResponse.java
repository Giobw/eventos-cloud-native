package cl.duoc.eventos.catalogo.dto;

import cl.duoc.eventos.catalogo.model.Compra;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Resumen de la compra: detalles del evento, número de entradas, precio unitario y total. */
public record CompraResponse(Long id, Long eventoId, String eventoCodigo, String eventoNombre,
                             LocalDateTime eventoFecha, int cantidad, BigDecimal precioUnitario,
                             BigDecimal total, String userId, String userName, LocalDateTime createdAt) {

    public static CompraResponse from(Compra c) {
        return new CompraResponse(c.getId(), c.getEventoId(), c.getEventoCodigo(), c.getEventoNombre(),
                c.getEventoFecha(), c.getCantidad(), c.getPrecioUnitario(), c.getTotal(),
                c.getUserId(), c.getUserName(), c.getCreatedAt());
    }
}
