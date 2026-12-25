package com.empresa.proyecto.reserva;

import com.empresa.proyecto.reserva.dto.ReservaRequest;
import com.empresa.proyecto.reserva.dto.ReservaResponse;
import com.empresa.proyecto.sala.Sala;
import com.empresa.proyecto.shared.ReferenciaResponse;
import com.empresa.proyecto.usuario.Usuario;
import org.springframework.stereotype.Component;

@Component
public class ReservaMapper {

    public Reserva toEntity(ReservaRequest request, Sala sala, Usuario usuario) {
        Reserva reserva = new Reserva();
        reserva.setUsuario(usuario);
        updateEntity(reserva, request, sala);
        return reserva;
    }

    public void updateEntity(Reserva reserva, ReservaRequest request, Sala sala) {
        reserva.setCodigo(request.codigo());
        reserva.setPrecio(request.precio());
        reserva.setFecha(request.fecha());
        reserva.setComentario(request.comentario());
        reserva.setEstado(request.estado());
        reserva.setSala(sala);
    }

    public ReservaResponse toResponse(Reserva reserva) {
        Sala sala = reserva.getSala();
        return new ReservaResponse(
                reserva.getId(),
                reserva.getCodigo(),
                reserva.getPrecio(),
                reserva.getFecha(),
                reserva.getComentario(),
                reserva.getEstado(),
                new ReferenciaResponse(sala.getId(), sala.getNombre()));
    }
}
