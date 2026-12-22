package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.infrastructure.adapters.webclient.config.CapacidadClientProperties;
import com.onclass.bootcamp.infrastructure.adapters.webclient.dto.CapacidadClientResponse;
import com.onclass.bootcamp.infrastructure.adapters.webclient.mapper.CapacidadClientMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Consulta a ms-capacidad. Los ids inexistentes llegan como ausencias en una respuesta 200, así que
 * cualquier estado de error, timeout o fallo de conexión significa que el servicio no está disponible.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadClientAdapter implements CapacidadClientPort {

    private static final String CAPACIDADES_DETALLE_PATH = "/api/capacidades/detalle";
    private static final String PARAMETRO_IDS = "ids";
    private static final String SEPARADOR_IDS = ",";

    private final WebClient capacidadWebClient;
    private final CapacidadClientProperties properties;
    private final CapacidadClientMapper capacidadClientMapper;

    @Override
    public Mono<Set<Long>> findExistingIds(List<Long> ids) {
        return capacidadWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(CAPACIDADES_DETALLE_PATH)
                        .queryParam(PARAMETRO_IDS, unirIds(ids))
                        .build())
                .retrieve()
                .bodyToFlux(CapacidadClientResponse.class)
                .collectList()
                .map(capacidadClientMapper::toIds)
                .timeout(properties.timeout())
                .onErrorMap(CapacidadClientAdapter::aServicioNoDisponible);
    }

    private static String unirIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
    }

    private static TechnicalException aServicioNoDisponible(Throwable error) {
        log.error("Falló la consulta de capacidades a ms-capacidad", error);
        return new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
    }
}
