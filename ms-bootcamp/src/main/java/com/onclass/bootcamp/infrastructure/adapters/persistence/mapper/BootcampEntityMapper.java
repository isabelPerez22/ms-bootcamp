package com.onclass.bootcamp.infrastructure.adapters.persistence.mapper;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    public BootcampResumen toResumen(BootcampEntity entity) {
        return new BootcampResumen(entity.id(), entity.nombre(), entity.fechaLanzamiento(), entity.duracionSemanas());
    }

    /**
     * Une cada bootcamp con sus asociaciones y conserva el orden de los bootcamps recibidos.
     */
    public List<Bootcamp> toModels(List<BootcampEntity> entities, List<BootcampCapacidadEntity> asociaciones) {
        Map<Long, List<Long>> capacidadIdsPorBootcamp = asociaciones.stream()
                .collect(Collectors.groupingBy(BootcampCapacidadEntity::bootcampId,
                        Collectors.mapping(BootcampCapacidadEntity::capacidadId, Collectors.toList())));
        return entities.stream()
                .map(entity -> toModel(entity, capacidadIdsPorBootcamp.get(entity.id())))
                .toList();
    }
}
