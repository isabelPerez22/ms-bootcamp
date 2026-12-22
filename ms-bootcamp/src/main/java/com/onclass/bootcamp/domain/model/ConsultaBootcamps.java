package com.onclass.bootcamp.domain.model;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;

/**
 * Página y orden solicitados. Un campo nulo significa que el valor recibido no se reconoció.
 */
public record ConsultaBootcamps(Integer pagina, Integer tamanio, CampoOrden campoOrden, DireccionOrden direccion) {

    public static final int PAGINA_MINIMA = 0;
    public static final int TAMANIO_MINIMO = 1;
    public static final int TAMANIO_MAXIMO = 50;

    public long desplazamiento() {
        return (long) pagina * tamanio;
    }
}
