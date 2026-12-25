package com.empresa.proyecto.reserva.dto;

import com.empresa.proyecto.reserva.EstadoReserva;
import com.empresa.proyecto.shared.ReferenciaResponse;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ReservaResponse(
        UUID id,
        String codigo,
        BigDecimal precio,
        LocalDate fecha,
        String comentario,
        EstadoReserva estado,
        ReferenciaResponse sala) {
}
