package com.onclass.bootcamp.domain.model;

import java.util.List;

public record Capacidad(Long id, String nombre, List<Tecnologia> tecnologias) {

    public Capacidad {
        tecnologias = List.copyOf(tecnologias);
    }
}
