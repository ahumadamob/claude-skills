package com.empresa.proyecto.categoria;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoriaService {

    private final CategoriaRepository repository;

    public CategoriaService(CategoriaRepository repository) {
        this.repository = repository;
    }

    /** Solo para otros services. Nunca para un controller. */
    public Optional<Categoria> findEntity(UUID id) {
        return repository.findById(id);
    }
}
