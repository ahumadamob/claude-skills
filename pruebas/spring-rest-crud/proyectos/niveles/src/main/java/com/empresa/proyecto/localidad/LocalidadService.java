package com.empresa.proyecto.localidad;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class LocalidadService {

    private final LocalidadRepository repository;

    public LocalidadService(LocalidadRepository repository) {
        this.repository = repository;
    }

    /** Solo para otros services. Nunca para un controller. */
    public Optional<Localidad> findEntity(UUID id) {
        return repository.findById(id);
    }
}
