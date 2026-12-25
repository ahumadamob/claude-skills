package com.empresa.proyecto.localidad;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface LocalidadRepository extends Repository<Localidad, UUID> {

    Localidad save(Localidad localidad);

    Optional<Localidad> findById(UUID id);
}
