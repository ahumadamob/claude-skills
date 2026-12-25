package com.empresa.proyecto.usuario;

import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository repository;

    public UsuarioService(UsuarioRepository repository) {
        this.repository = repository;
    }

    /** Solo para otros services. Nunca para un controller. */
    public Optional<Usuario> findEntity(UUID id) {
        return repository.findById(id);
    }
}
