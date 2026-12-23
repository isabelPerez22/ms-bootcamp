package com.onclass.bootcamp.infrastructure.adapters.webclient.dto;

import java.time.LocalDate;
import java.util.List;

public record ReporteClientRequest(String nombre, String descripcion, LocalDate fechaLanzamiento,
                                   Integer duracionSemanas, List<CapacidadReporteRequest> capacidades) {
}
