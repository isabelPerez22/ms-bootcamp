package com.onclass.bootcamp.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Set;

public interface CapacidadClientPort {

    /**
     * Retorna, de los ids dados, los que corresponden a capacidades existentes.
     */
    Mono<Set<Long>> findExistingIds(List<Long> ids);
}
