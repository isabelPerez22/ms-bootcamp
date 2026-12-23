package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Datos básicos de un bootcamp")
public record BootcampResumenResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Bootcamp Backend") String nombre,
        @Schema(example = "2027-02-01") LocalDate fechaLanzamiento,
        @Schema(example = "12") Integer duracionSemanas) {
}
