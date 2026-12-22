package com.onclass.bootcamp.domain.api;

import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import reactor.core.publisher.Mono;

public interface BootcampServicePort {

    Mono<Bootcamp> registrarBootcamp(Bootcamp bootcamp);

    /**
     * Retorna la página solicitada; cada bootcamp trae sus capacidades con sus tecnologías.
     */
    Mono<Pagina<BootcampDetalle>> listarBootcamps(ConsultaBootcamps consulta);

    /**
     * Elimina el bootcamp y las capacidades que solo él usaba. Si algo falla, el bootcamp se conserva.
     */
    Mono<Void> eliminarBootcamp(Long id);
}
