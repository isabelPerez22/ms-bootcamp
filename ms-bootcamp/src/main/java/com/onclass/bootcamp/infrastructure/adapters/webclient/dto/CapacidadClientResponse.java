package com.onclass.bootcamp.infrastructure.adapters.webclient.dto;

import java.util.List;

/** Parte de la respuesta de ms-capacidad que usa este servicio; los demás campos se ignoran. */
public record CapacidadClientResponse(Long id, String nombre, List<TecnologiaClientResponse> tecnologias) {

    public CapacidadClientResponse {
        tecnologias = tecnologias == null ? List.of() : List.copyOf(tecnologias);
    }
}
