package cl.duoc.eventos.bff.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class CompraDtos {

    private CompraDtos() {
    }

    /** Lo que envía el cliente: el evento y la cantidad. userId y userName son opcionales (por defecto, los del token). */
    public record CompraBffRequest(
            @NotNull(message = "eventoId es obligatorio")
            Long eventoId,

            @Min(value = 1, message = "cantidad debe ser al menos 1")
            @Max(value = 10, message = "cantidad admite máximo 10 entradas por compra")
            int cantidad,

            @Pattern(regexp = "^[A-Za-z0-9_-]{1,50}$",
                    message = "userId solo admite letras, números, guion y guion bajo (máx. 50)")
            String userId,

            @Size(max = 120, message = "userName admite máximo 120 caracteres")
            String userName) {
    }

    /** Solicitud al servicio de eventos. */
    public record CompraRequestDto(Long eventoId, int cantidad, String userId, String userName) {
    }

    /** Resumen de compra que devuelve el servicio de eventos. */
    public record CompraDto(Long id, Long eventoId, String eventoCodigo, String eventoNombre,
                            LocalDateTime eventoFecha, int cantidad, BigDecimal precioUnitario, BigDecimal total,
                            String userId, String userName, LocalDateTime createdAt) {
    }

    /** Solicitud al servicio de tickets. */
    public record TicketRequestDto(String eventId, String eventName, String userId, String userName,
                                   String seat, BigDecimal price, String status) {
    }

    /** Ticket generado por el servicio de tickets. */
    public record TicketDto(Long id, String code, String eventId, String eventName, String userId,
                            String userName, String seat, BigDecimal price, String status, String fileName,
                            String s3Key, boolean uploadedToS3) {
    }

    /** Respuesta final al cliente: resumen de compra + tickets + cola donde quedó el mensaje. */
    public record CompraResultado(CompraDto compra, List<TicketDto> tickets, String cola) {
    }
}
