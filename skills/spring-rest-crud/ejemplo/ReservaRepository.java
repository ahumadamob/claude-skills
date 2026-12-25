package com.empresa.proyecto.reserva;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

public interface ReservaRepository extends Repository<Reserva, UUID> {

    Reserva save(Reserva reserva);

    void delete(Reserva reserva);

    void flush();

    Optional<Reserva> findByIdAndUsuarioId(UUID id, UUID usuarioId);

    @EntityGraph(attributePaths = "sala")
    Page<Reserva> findByUsuarioId(UUID usuarioId, Pageable pageable);

    boolean existsByUsuarioIdAndCodigoIgnoreCase(UUID usuarioId, String codigo);

    boolean existsByUsuarioIdAndCodigoIgnoreCaseAndIdNot(UUID usuarioId, String codigo, UUID id);
}
