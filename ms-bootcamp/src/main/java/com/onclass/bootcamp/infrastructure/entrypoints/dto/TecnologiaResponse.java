package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tecnología asociada a una capacidad")
public record TecnologiaResponse(
        @Schema(example = "1") Long id,
        @Schema(example = "Java") String nombre) {
}
