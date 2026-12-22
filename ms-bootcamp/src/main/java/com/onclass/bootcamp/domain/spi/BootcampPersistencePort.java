package com.onclass.bootcamp.domain.spi;

import com.onclass.bootcamp.domain.model.Bootcamp;
import reactor.core.publisher.Mono;

public interface BootcampPersistencePort {

    /**
     * Guarda el bootcamp y sus asociaciones con capacidades de forma atómica.
     */
    Mono<Bootcamp> save(Bootcamp bootcamp);
}
