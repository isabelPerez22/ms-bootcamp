package com.onclass.bootcamp.infrastructure.adapters.webclient.mapper;

import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.CapacidadReporteRequest;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.ReporteClientRequest;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.TecnologiaReporteRequest;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReporteClientMapper {

    public ReporteClientRequest toRequest(BootcampDetalle bootcamp) {
        return new ReporteClientRequest(bootcamp.nombre(), bootcamp.descripcion(), bootcamp.fechaLanzamiento(),
                bootcamp.duracionSemanas(), toCapacidades(bootcamp.capacidades()));
    }

    private static List<CapacidadReporteRequest> toCapacidades(List<Capacidad> capacidades) {
        return capacidades.stream()
                .map(capacidad -> new CapacidadReporteRequest(
                        capacidad.id(), capacidad.nombre(), toTecnologias(capacidad.tecnologias())))
                .toList();
    }

    private static List<TecnologiaReporteRequest> toTecnologias(List<Tecnologia> tecnologias) {
        return tecnologias.stream()
                .map(tecnologia -> new TecnologiaReporteRequest(tecnologia.id(), tecnologia.nombre()))
                .toList();
    }
}
