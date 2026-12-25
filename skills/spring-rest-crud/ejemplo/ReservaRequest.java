package com.empresa.proyecto.reserva.dto;

import com.empresa.proyecto.reserva.EstadoReserva;
import com.empresa.proyecto.shared.Textos;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReservaRequest(
        @NotBlank @Size(max = 20) String codigo,
        @NotNull @Digits(integer = 13, fraction = 2) @Positive BigDecimal precio,
        @NotNull LocalDate fecha,
        @Size(max = 200) String comentario,
        @NotNull EstadoReserva estado,
        @NotNull UUID salaId) {

    public ReservaRequest {
        codigo = Textos.limpiar(codigo);
        comentario = Textos.limpiar(comentario);
    }
}
