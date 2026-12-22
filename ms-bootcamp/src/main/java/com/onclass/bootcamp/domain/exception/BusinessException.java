package com.onclass.bootcamp.domain.exception;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import lombok.Getter;

@Getter
public class BusinessException extends RuntimeException {

    private final TechnicalMessage technicalMessage;

    public BusinessException(TechnicalMessage technicalMessage) {
        super(technicalMessage.getMessage());
        this.technicalMessage = technicalMessage;
    }

    /**
     * @param detalle información adicional para el cliente; se agrega al mensaje de la respuesta
     */
    public BusinessException(TechnicalMessage technicalMessage, String detalle) {
        super(technicalMessage.getMessage() + ": " + detalle);
        this.technicalMessage = technicalMessage;
    }
}
