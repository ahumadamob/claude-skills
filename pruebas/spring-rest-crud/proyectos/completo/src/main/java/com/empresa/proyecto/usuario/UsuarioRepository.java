package com.empresa.proyecto.usuario;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface UsuarioRepository extends Repository<Usuario, UUID> {

    Usuario save(Usuario usuario);

    Optional<Usuario> findById(UUID id);
}
