package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import reactor.core.publisher.Mono;

final class ConsultaBootcampsValidator {

    private ConsultaBootcampsValidator() {
    }

    static Mono<ConsultaBootcamps> validar(ConsultaBootcamps consulta) {
        if (esPaginaInvalida(consulta.pagina()) || esTamanioInvalido(consulta.tamanio())) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PAGINACION));
        }
        if (consulta.campoOrden() == null || consulta.direccion() == null) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_ORDEN));
        }
        return Mono.just(consulta);
    }

    private static boolean esPaginaInvalida(Integer pagina) {
        return pagina == null || pagina < ConsultaBootcamps.PAGINA_MINIMA;
    }

    private static boolean esTamanioInvalido(Integer tamanio) {
        return tamanio == null
                || tamanio < ConsultaBootcamps.TAMANIO_MINIMO
                || tamanio > ConsultaBootcamps.TAMANIO_MAXIMO;
    }
}
