package com.onclass.bootcamp.infrastructure.entrypoints.mapper;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampRequest;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.BootcampResponse;
import org.springframework.stereotype.Component;

@Component
public class BootcampDtoMapper {

    public Bootcamp toModel(BootcampRequest request) {
        return Bootcamp.builder()
                .nombre(request.nombre())
                .descripcion(request.descripcion())
                .fechaLanzamiento(request.fechaLanzamiento())
                .duracionSemanas(request.duracionSemanas())
                .capacidadIds(request.capacidadIds())
                .build();
    }

    public BootcampResponse toResponse(Bootcamp bootcamp) {
        return new BootcampResponse(bootcamp.id(), bootcamp.nombre(), bootcamp.descripcion(),
                bootcamp.fechaLanzamiento(), bootcamp.duracionSemanas(), bootcamp.capacidadIds());
    }
}
