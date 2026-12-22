package com.onclass.bootcamp.infrastructure.adapters.persistence.entity;

import org.springframework.data.relational.core.mapping.Table;

/** Sin {@code @Id}: la llave primaria es compuesta y las filas solo se insertan. */
@Table("bootcamp_capacidad")
public record BootcampCapacidadEntity(Long bootcampId, Long capacidadId) {
}
