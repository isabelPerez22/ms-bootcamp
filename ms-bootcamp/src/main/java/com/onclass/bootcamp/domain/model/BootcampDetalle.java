package com.onclass.bootcamp.domain.model;

import java.time.LocalDate;
import java.util.List;

/** Bootcamp con los datos de sus capacidades, no solo sus ids. */
public record BootcampDetalle(Long id, String nombre, String descripcion, LocalDate fechaLanzamiento,
                              Integer duracionSemanas, List<Capacidad> capacidades) {

    public BootcampDetalle {
        capacidades = List.copyOf(capacidades);
    }
}
