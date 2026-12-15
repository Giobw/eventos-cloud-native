package cl.duoc.eventos.catalogo.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Datos para agregar un evento al catálogo. */
public record EventoRequest(
        @NotBlank(message = "codigo es obligatorio")
        @Pattern(regexp = "^[A-Za-z0-9_-]{1,50}$",
                message = "codigo solo admite letras, números, guion y guion bajo (máx. 50)")
        String codigo,

        @NotBlank(message = "nombre es obligatorio")
        @Size(max = 120, message = "nombre admite máximo 120 caracteres")
        String nombre,

        @NotNull(message = "fecha es obligatoria (formato 2027-01-15T20:00:00)")
        LocalDateTime fecha,

        @NotNull(message = "precio es obligatorio")
        @DecimalMin(value = "0.0", message = "precio no puede ser negativo")
        BigDecimal precio,

        @Min(value = 1, message = "entradasDisponibles debe ser al menos 1")
        int entradasDisponibles) {
}
