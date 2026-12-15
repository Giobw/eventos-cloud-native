package cl.duoc.eventos.catalogo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** El cliente elige un evento y la cantidad de entradas. */
public record CompraRequest(
        @NotNull(message = "eventoId es obligatorio")
        Long eventoId,

        @Min(value = 1, message = "cantidad debe ser al menos 1")
        @Max(value = 10, message = "cantidad admite máximo 10 entradas por compra")
        int cantidad,

        @NotBlank(message = "userId es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,50}$",
                message = "userId solo admite letras, números, guion y guion bajo (máx. 50)")
        String userId,

        @NotBlank(message = "userName es obligatorio")
        @Size(max = 120, message = "userName admite máximo 120 caracteres")
        String userName) {
}
