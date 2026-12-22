package com.onclass.bootcamp.infrastructure.adapters.persistence.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;

@Table("bootcamps")
public record BootcampEntity(@Id Long id, String nombre, String descripcion, LocalDate fechaLanzamiento,
                             Integer duracionSemanas) {
}
