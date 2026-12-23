package com.onclass.bootcamp.domain.spi;

import com.onclass.bootcamp.domain.model.BootcampDetalle;

public interface ReporteClientPort {

    /**
     * Inicia en segundo plano el envío del bootcamp al servicio de reporte. Retorna sin esperar el resultado
     * y un fallo del envío no llega a quien lo llama.
     */
    void enviarReporte(BootcampDetalle bootcamp);
}
