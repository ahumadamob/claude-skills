package com.empresa.proyecto.pais;

import com.empresa.proyecto.shared.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "pais")
public class Pais extends BaseEntity {

    @Column(name = "nombre", nullable = false, length = 100)
    private String nombre;

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
