package com.onclass.bootcamp.domain.model;

import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Builder(toBuilder = true)
public record Bootcamp(Long id, String nombre, String descripcion, LocalDate fechaLanzamiento,
                       Integer duracionSemanas, List<Long> capacidadIds) {

    public static final int LONGITUD_MAXIMA_NOMBRE = 50;
    public static final int LONGITUD_MAXIMA_DESCRIPCION = 90;
    public static final int MINIMO_SEMANAS = 1;
    public static final int MINIMO_CAPACIDADES = 1;
    public static final int MAXIMO_CAPACIDADES = 4;

    public Bootcamp {
        // toList() copia sin rechazar nulos: un id nulo se reporta al validar, no al construir
        capacidadIds = capacidadIds == null ? List.of() : capacidadIds.stream().toList();
    }
}
