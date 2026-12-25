package com.empresa.proyecto.categoria;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface CategoriaRepository extends Repository<Categoria, UUID> {

    Categoria save(Categoria categoria);

    Optional<Categoria> findById(UUID id);
}
