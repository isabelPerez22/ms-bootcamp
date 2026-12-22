package com.onclass.bootcamp.infrastructure.adapters.persistence.mapper;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class BootcampEntityMapper {

    public BootcampEntity toEntity(Bootcamp bootcamp) {
        return new BootcampEntity(bootcamp.id(), bootcamp.nombre(), bootcamp.descripcion(),
                bootcamp.fechaLanzamiento(), bootcamp.duracionSemanas());
    }

    public List<BootcampCapacidadEntity> toAsociaciones(Long bootcampId, List<Long> capacidadIds) {
        return capacidadIds.stream()
                .map(capacidadId -> new BootcampCapacidadEntity(bootcampId, capacidadId))
                .toList();
    }

    public Bootcamp toModel(BootcampEntity entity, List<Long> capacidadIds) {
        return Bootcamp.builder()
                .id(entity.id())
                .nombre(entity.nombre())
                .descripcion(entity.descripcion())
                .fechaLanzamiento(entity.fechaLanzamiento())
                .duracionSemanas(entity.duracionSemanas())
                .capacidadIds(capacidadIds)
                .build();
    }
}
