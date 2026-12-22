package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Bootcamp con sus capacidades")
public record BootcampDetalleResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Bootcamp Backend") String nombre,
        @Schema(example = "Formación en servicios reactivos con Java") String descripcion,
        @Schema(example = "2027-02-01") LocalDate fechaLanzamiento,
        @Schema(example = "12") Integer duracionSemanas,
        List<CapacidadResponse> capacidades) {
}
