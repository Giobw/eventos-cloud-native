package cl.duoc.eventos.bff.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Mensaje que viaja por las colas: una compra creada, o un ticket modificado o eliminado. */
public record MensajeCola(
        String messageId,
        String tipo,            // COMPRA_CREADA | TICKET_MODIFICADO | TICKET_ELIMINADO
        Long compraId,
        Long ticketId,
        List<Long> ticketIds,
        String eventId,
        String eventName,
        String userId,
        String userName,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal total,
        String detalle,
        LocalDateTime occurredAt) {

    public static final String COMPRA_CREADA = "COMPRA_CREADA";
    public static final String TICKET_MODIFICADO = "TICKET_MODIFICADO";
    public static final String TICKET_ELIMINADO = "TICKET_ELIMINADO";

    public static MensajeCola compra(Long compraId, List<Long> ticketIds, String eventId, String eventName,
                                     String userId, String userName, int cantidad, BigDecimal precioUnitario,
                                     BigDecimal total) {
        return new MensajeCola(UUID.randomUUID().toString(), COMPRA_CREADA, compraId, null, ticketIds, eventId,
                eventName, userId, userName, cantidad, precioUnitario, total,
                "Compra de " + cantidad + " entrada(s) para " + eventName, LocalDateTime.now());
    }

    public static MensajeCola ticket(String tipo, Long ticketId, String eventId, String eventName,
                                     String userId, String userName, BigDecimal precio, String detalle) {
        return new MensajeCola(UUID.randomUUID().toString(), tipo, null, ticketId, List.of(ticketId), eventId,
                eventName, userId, userName, 1, precio, precio, detalle, LocalDateTime.now());
    }
}
