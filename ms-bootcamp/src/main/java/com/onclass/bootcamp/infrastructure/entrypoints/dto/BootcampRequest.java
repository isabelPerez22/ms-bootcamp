package com.onclass.bootcamp.infrastructure.entrypoints.dto;

import com.onclass.bootcamp.domain.model.Bootcamp;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.util.List;

@Schema(description = "Datos para registrar un bootcamp")
public record BootcampRequest(
        @Schema(description = "Nombre del bootcamp", example = "Bootcamp Backend",
                maxLength = Bootcamp.LONGITUD_MAXIMA_NOMBRE, requiredMode = Schema.RequiredMode.REQUIRED)
        String nombre,
        @Schema(description = "Descripción del bootcamp", example = "Formación en servicios reactivos con Java",
                maxLength = Bootcamp.LONGITUD_MAXIMA_DESCRIPCION, requiredMode = Schema.RequiredMode.REQUIRED)
        String descripcion,
        @Schema(description = "Fecha de lanzamiento, con formato AAAA-MM-DD", example = "2027-02-01",
                requiredMode = Schema.RequiredMode.REQUIRED)
        LocalDate fechaLanzamiento,
        @Schema(description = "Duración en semanas", example = "12", minimum = "" + Bootcamp.MINIMO_SEMANAS,
                requiredMode = Schema.RequiredMode.REQUIRED)
        Integer duracionSemanas,
        @ArraySchema(
                arraySchema = @Schema(description = "Ids de las capacidades asociadas, sin repetir",
                        example = "[1, 2]", requiredMode = Schema.RequiredMode.REQUIRED),
                minItems = Bootcamp.MINIMO_CAPACIDADES, maxItems = Bootcamp.MAXIMO_CAPACIDADES, uniqueItems = true)
        List<Long> capacidadIds) {
}
