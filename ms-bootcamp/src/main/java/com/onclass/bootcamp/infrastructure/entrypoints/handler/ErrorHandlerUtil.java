package com.onclass.bootcamp.infrastructure.entrypoints.handler;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ErrorResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import org.springframework.web.server.UnsupportedMediaTypeStatusException;
import reactor.core.publisher.Mono;
import tools.jackson.databind.exc.MismatchedInputException;

import java.time.Instant;
import java.time.LocalDate;

@Slf4j
@Component
public class ErrorHandlerUtil {

    public Mono<ServerResponse> handleError(Throwable error) {
        if (error instanceof BusinessException businessException) {
            return buildResponse(businessException.getTechnicalMessage(), businessException.getMessage());
        }
        if (error instanceof TechnicalException technicalException) {
            return buildResponse(technicalException.getTechnicalMessage());
        }
        if (error instanceof ServerWebInputException || error instanceof UnsupportedMediaTypeStatusException) {
            log.warn("Solicitud con cuerpo ilegible: {}", error.getMessage());
            return buildResponse(esFechaIlegible(error)
                    ? TechnicalMessage.INVALID_FECHA
                    : TechnicalMessage.INVALID_REQUEST);
        }
        log.error("Error no controlado", error);
        return buildResponse(TechnicalMessage.INTERNAL_ERROR);
    }

    /** Una fecha mal escrita o inexistente falla al leer el JSON, antes de llegar al dominio. */
    private static boolean esFechaIlegible(Throwable error) {
        for (Throwable causa = error; causa != null; causa = causa.getCause()) {
            if (causa instanceof MismatchedInputException lectura) {
                return LocalDate.class.equals(lectura.getTargetType());
            }
        }
        return false;
    }

    private Mono<ServerResponse> buildResponse(TechnicalMessage technicalMessage) {
        return buildResponse(technicalMessage, technicalMessage.getMessage());
    }

    private Mono<ServerResponse> buildResponse(TechnicalMessage technicalMessage, String message) {
        return ServerResponse.status(technicalMessage.getHttpStatus())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new ErrorResponse(technicalMessage.getCode(), message, Instant.now()));
    }
}
