package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Capacidad asociada a un bootcamp, con sus tecnologías")
public record CapacidadResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Backend Java") String nombre,
        List<TecnologiaResponse> tecnologias) {
}
