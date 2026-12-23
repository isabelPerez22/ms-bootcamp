package com.onclass.bootcamp.domain.spi;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import reactor.core.publisher.Mono;

import java.util.List;

public interface BootcampPersistencePort {

    /**
     * Guarda el bootcamp y sus asociaciones con capacidades de forma atómica.
     */
    Mono<Bootcamp> save(Bootcamp bootcamp);

    /**
     * Retorna la página solicitada, ya ordenada. Los empates se resuelven por id ascendente.
     */
    Mono<Pagina<Bootcamp>> findPage(ConsultaBootcamps consulta);

    /**
     * Busca los datos básicos de los bootcamps con los ids dados; los que no existen se omiten.
     */
    Mono<List<BootcampResumen>> findAllByIds(List<Long> ids);

    /**
     * Indica si el bootcamp existe y lo bloquea hasta que termine la transacción en curso.
     */
    Mono<Boolean> existsByIdForUpdate(Long id);

    /**
     * Retorna los ids de las capacidades asociadas a este bootcamp y a ningún otro; vacía si no hay.
     */
    Mono<List<Long>> findCapacidadIdsExclusivas(Long bootcampId);

    /**
     * Borra el bootcamp y sus asociaciones con capacidades.
     */
    Mono<Void> deleteById(Long id);
}
