package com.onclass.bootcamp.infrastructure.adapters.webclient.dto;

import java.util.List;

public record CapacidadReporteRequest(Long id, String nombre, List<TecnologiaReporteRequest> tecnologias) {
}
