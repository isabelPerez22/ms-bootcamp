package com.onclass.bootcamp.infrastructure.adapters.webclient.mapper;

import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.CapacidadClientResponse;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.TecnologiaClientResponse;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class CapacidadClientMapper {

    public Set<Long> toIds(List<CapacidadClientResponse> capacidades) {
        return capacidades.stream()
                .map(CapacidadClientResponse::id)
                .collect(Collectors.toSet());
    }

    public List<Capacidad> toModels(List<CapacidadClientResponse> capacidades) {
        return capacidades.stream()
                .map(capacidad -> new Capacidad(
                        capacidad.id(), capacidad.nombre(), toTecnologias(capacidad.tecnologias())))
                .toList();
    }

    private static List<Tecnologia> toTecnologias(List<TecnologiaClientResponse> tecnologias) {
        return tecnologias.stream()
                .map(tecnologia -> new Tecnologia(tecnologia.id(), tecnologia.nombre()))
                .toList();
    }
}
