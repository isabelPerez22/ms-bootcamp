package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.api.BootcampServicePort;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class BootcampUseCase implements BootcampServicePort {

    private static final String SEPARADOR_IDS = ", ";

    private final BootcampPersistencePort bootcampPersistencePort;
    private final CapacidadClientPort capacidadClientPort;

    @Override
    public Mono<Bootcamp> registrarBootcamp(Bootcamp bootcamp) {
        return Mono.justOrEmpty(bootcamp)
                .switchIfEmpty(Mono.error(() -> new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .map(BootcampUseCase::normalizar)
                .flatMap(BootcampValidator::validar)
                .flatMap(this::verificarCapacidadesExistentes)
                .flatMap(bootcampPersistencePort::save);
    }

    private static Bootcamp normalizar(Bootcamp bootcamp) {
        return bootcamp.toBuilder()
                .nombre(recortar(bootcamp.nombre()))
                .descripcion(recortar(bootcamp.descripcion()))
                .build();
    }

    private static String recortar(String valor) {
        return valor == null ? null : valor.trim();
    }

    private Mono<Bootcamp> verificarCapacidadesExistentes(Bootcamp bootcamp) {
        return capacidadClientPort.findExistingIds(bootcamp.capacidadIds())
                .map(existentes -> buscarFaltantes(bootcamp.capacidadIds(), existentes))
                .flatMap(faltantes -> faltantes.isEmpty()
                        ? Mono.just(bootcamp)
                        : Mono.error(crearErrorCapacidadesInexistentes(faltantes)));
    }

    private static List<Long> buscarFaltantes(List<Long> solicitados, Set<Long> existentes) {
        return solicitados.stream()
                .filter(id -> !existentes.contains(id))
                .toList();
    }

    private static BusinessException crearErrorCapacidadesInexistentes(List<Long> faltantes) {
        String ids = faltantes.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(SEPARADOR_IDS));
        return new BusinessException(TechnicalMessage.CAPACIDAD_NOT_FOUND, ids);
    }
}
