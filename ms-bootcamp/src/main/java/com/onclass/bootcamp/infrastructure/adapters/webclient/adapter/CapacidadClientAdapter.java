package com.onclass.bootcamp.infrastructure.adapters.webclient.adapter;

import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import org.springframework.stereotype.Component;

@Component
public class CapacidadClientAdapter implements CapacidadClientPort {

    // TODO: al implementar las llamadas con WebClient, traducir los errores así:
    //  - 404 -> BusinessException(CAPACIDAD_NOT_FOUND)
    //  - 5xx, timeout y conexión rechazada -> TechnicalException(CAPACIDAD_SERVICE_ERROR)
}
