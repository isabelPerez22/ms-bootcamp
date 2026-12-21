package com.onclass.bootcamp.infrastructure.entrypoints.handler;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.infrastructure.entrypoints.dto.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.server.EntityResponse;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(OutputCaptureExtension.class)
class ErrorHandlerUtilTest {

    private final ErrorHandlerUtil errorHandlerUtil = new ErrorHandlerUtil();

    @Test
    void businessExceptionUsaStatusYCodeDeSuTechnicalMessage() {
        verifyResponse(new BusinessException(TechnicalMessage.BOOTCAMP_ALREADY_EXISTS),
                409, "BOO-409", "El bootcamp ya existe");
    }

    @Test
    void technicalExceptionUsaStatusYCodeDeSuTechnicalMessage() {
        verifyResponse(new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR),
                503, "BOO-503-1", "Error al comunicarse con el servicio de capacidad");
    }

    @Test
    void excepcionNoControladaResponde500YSeLogueaConStacktrace(CapturedOutput output) {
        verifyResponse(new IllegalStateException("detalle interno"),
                500, "BOO-500", "Error interno del servicio");

        assertThat(output.getAll())
                .contains("java.lang.IllegalStateException: detalle interno")
                .contains("at " + ErrorHandlerUtilTest.class.getName());
    }

    private void verifyResponse(Throwable error, int status, String code, String message) {
        StepVerifier.create(errorHandlerUtil.handleError(error))
                .assertNext(response -> {
                    assertThat(response.statusCode().value()).isEqualTo(status);
                    assertThat(response.headers().getContentType()).isEqualTo(MediaType.APPLICATION_JSON);
                    ErrorResponse body = (ErrorResponse) ((EntityResponse<?>) response).entity();
                    assertThat(body.code()).isEqualTo(code);
                    assertThat(body.message()).isEqualTo(message);
                    assertThat(body.timestamp()).isNotNull();
                })
                .verifyComplete();
    }
}
