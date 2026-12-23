package com.onclass.bootcamp.domain.spi;

import com.onclass.bootcamp.domain.model.Capacidad;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacidadClientPort {

    /**
     * Busca en una sola llamada las capacidades con los ids dados; las que no existen se omiten.
     */
    Mono<List<Capacidad>> findAllByIds(List<Long> ids);

    /**
     * Elimina las capacidades con los ids dados y las tecnologías que solo ellas usaban.
     */
    Mono<Void> deleteAllByIds(List<Long> ids);
}
