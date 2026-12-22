package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Página de bootcamps")
public record BootcampPaginaResponse(
        List<BootcampDetalleResponse> content,
        @Schema(example = "0") int page,
        @Schema(example = "10") int size,
        @Schema(example = "25") long totalElements,
        @Schema(example = "3") long totalPages) {
}
