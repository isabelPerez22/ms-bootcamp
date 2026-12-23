package com.onclass.bootcamp.domain.model;

import java.time.LocalDate;

/** Datos básicos de un bootcamp, sin sus capacidades. */
public record BootcampResumen(Long id, String nombre, LocalDate fechaLanzamiento, Integer duracionSemanas) {
}
