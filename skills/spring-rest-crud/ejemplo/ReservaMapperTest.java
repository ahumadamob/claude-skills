package com.empresa.proyecto.reserva;

import static org.assertj.core.api.Assertions.assertThat;

import com.empresa.proyecto.reserva.dto.ReservaRequest;
import com.empresa.proyecto.reserva.dto.ReservaResponse;
import com.empresa.proyecto.sala.Sala;
import com.empresa.proyecto.shared.ReferenciaResponse;
import com.empresa.proyecto.usuario.Usuario;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ReservaMapperTest {

    private final ReservaMapper mapper = new ReservaMapper();

    @Test
    void toEntity_copiaTodosLosCampos() {
        Sala sala = sala("Sala Norte");
        Usuario usuario = new Usuario();

        Reserva reserva = mapper.toEntity(request(sala), sala, usuario);

        assertThat(reserva.getUsuario()).isSameAs(usuario);
        assertThat(reserva.getCodigo()).isEqualTo("R-1");
        assertThat(reserva.getPrecio()).isEqualByComparingTo("1500.50");
        assertThat(reserva.getFecha()).isEqualTo(LocalDate.of(2026, 3, 15));
        assertThat(reserva.getComentario()).isEqualTo("Con proyector");
        assertThat(reserva.getEstado()).isEqualTo(EstadoReserva.CONFIRMADA);
        assertThat(reserva.getSala()).isSameAs(sala);
        // Falla si se agrega un atributo a la entidad y el mapper no lo copia.
        assertThat(reserva).hasNoNullFieldsOrPropertiesExcept("id");
    }

    @Test
    void updateEntity_noCambiaElDueno() {
        Sala sala = sala("Sala Norte");
        Usuario usuario = new Usuario();
        Reserva reserva = new Reserva();
        reserva.setUsuario(usuario);

        mapper.updateEntity(reserva, request(sala), sala);

        assertThat(reserva.getUsuario()).isSameAs(usuario);
        assertThat(reserva).hasNoNullFieldsOrPropertiesExcept("id");
    }

    @Test
    void toResponse_copiaTodosLosCampos() {
        Sala sala = sala("Sala Norte");
        Reserva reserva = mapper.toEntity(request(sala), sala, new Usuario());
        ReflectionTestUtils.setField(reserva, "id", UUID.randomUUID());

        ReservaResponse response = mapper.toResponse(reserva);

        assertThat(response).isEqualTo(new ReservaResponse(
                reserva.getId(),
                "R-1",
                new BigDecimal("1500.50"),
                LocalDate.of(2026, 3, 15),
                "Con proyector",
                EstadoReserva.CONFIRMADA,
                new ReferenciaResponse(sala.getId(), "Sala Norte")));
        assertThat(response).hasNoNullFieldsOrProperties();
    }

    private static ReservaRequest request(Sala sala) {
        return new ReservaRequest(
                "R-1",
                new BigDecimal("1500.50"),
                LocalDate.of(2026, 3, 15),
                "Con proyector",
                EstadoReserva.CONFIRMADA,
                sala.getId());
    }

    private static Sala sala(String nombre) {
        Sala sala = new Sala();
        ReflectionTestUtils.setField(sala, "id", UUID.randomUUID());
        sala.setNombre(nombre);
        return sala;
    }
}
