package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import org.springframework.stereotype.Component;

@Component
public class ReporteClientAdapter implements ReporteClientPort {

    // TODO: al implementar las llamadas con WebClient, ante cualquier fallo solo hacer log.warn
    //  y completar vacío (onErrorResume -> Mono.empty()). El error NO se propaga:
    //  el registro del bootcamp no debe fallar por el reporte.
}
