package com.onclass.bootcamp.domain.spi;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import reactor.core.publisher.Mono;

public interface BootcampPersistencePort {

    /**
     * Guarda el bootcamp y sus asociaciones con capacidades de forma atómica.
     */
    Mono<Bootcamp> save(Bootcamp bootcamp);

    /**
     * Retorna la página solicitada, ya ordenada. Los empates se resuelven por id ascendente.
     */
    Mono<Pagina<Bootcamp>> findPage(ConsultaBootcamps consulta);
}
