package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Capacidad;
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
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Llamadas a ms-capacidad. Los ids inexistentes no son un error para ese servicio (se omiten al consultar
 * y se ignoran al eliminar), así que cualquier estado de error, timeout o fallo de conexión significa que el servicio no está disponible.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CapacidadClientAdapter implements CapacidadClientPort {

    private static final String CAPACIDADES_PATH = "/api/capacidades";
    private static final String CAPACIDADES_DETALLE_PATH = CAPACIDADES_PATH + "/detalle";
    private static final String PARAMETRO_IDS = "ids";
    private static final String SEPARADOR_IDS = ",";

    private final WebClient capacidadWebClient;
    private final CapacidadClientProperties properties;
    private final CapacidadClientMapper capacidadClientMapper;

    @Override
    public Mono<Set<Long>> findExistingIds(List<Long> ids) {
        return consultarCapacidades(ids, capacidadClientMapper::toIds);
    }

    @Override
    public Mono<List<Capacidad>> findAllByIds(List<Long> ids) {
        return consultarCapacidades(ids, capacidadClientMapper::toModels)
                .doOnNext(capacidades -> avisarSiFaltan(ids.size() - capacidades.size()));
    }

    /**
     * Se llama dentro de la transacción que elimina el bootcamp, una excepción intencional para poder revertirla
     * si esto falla. El timeout limita cuánto retiene la conexión y los bloqueos; por eso tampoco hay reintentos.
     */
    @Override
    public Mono<Void> deleteAllByIds(List<Long> ids) {
        return capacidadWebClient.delete()
                .uri(uriBuilder -> uriBuilder.path(CAPACIDADES_PATH)
                        .queryParam(PARAMETRO_IDS, unirIds(ids))
                        .build())
                .retrieve()
                .toBodilessEntity()
                .timeout(properties.timeoutEliminacion())
                .onErrorMap(error -> aServicioNoDisponible("eliminación", error))
                .then();
    }

    private <T> Mono<T> consultarCapacidades(List<Long> ids, Function<List<CapacidadClientResponse>, T> conversor) {
        return capacidadWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(CAPACIDADES_DETALLE_PATH)
                        .queryParam(PARAMETRO_IDS, unirIds(ids))
                        .build())
                .retrieve()
                .bodyToFlux(CapacidadClientResponse.class)
                .collectList()
                .map(conversor)
                .timeout(properties.timeout())
                .onErrorMap(error -> aServicioNoDisponible("consulta", error));
    }

    private static String unirIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
    }

    private static void avisarSiFaltan(int faltantes) {
        if (faltantes > 0) {
            log.warn("ms-capacidad no devolvió {} de las capacidades asociadas; se omiten del listado", faltantes);
        }
    }

    private static TechnicalException aServicioNoDisponible(String operacion, Throwable error) {
        log.error("Falló la {} de capacidades en ms-capacidad", operacion, error);
        return new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
    }
}
