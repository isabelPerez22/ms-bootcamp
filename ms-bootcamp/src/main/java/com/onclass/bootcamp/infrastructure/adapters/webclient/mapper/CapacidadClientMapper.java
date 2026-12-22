package com.onclass.bootcamp.infrastructure.adapters.webclient.mapper;

import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.CapacidadClientResponse;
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
}
