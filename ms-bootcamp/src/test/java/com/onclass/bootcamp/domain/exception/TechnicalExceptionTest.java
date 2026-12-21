package com.onclass.bootcamp.domain.exception;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class TechnicalExceptionTest {

    @Test
    void exponeElTechnicalMessageYUsaSuMensaje() {
        TechnicalMessage expected = TechnicalMessage.CAPACIDAD_SERVICE_ERROR;

        StepVerifier.create(Mono.error(new TechnicalException(expected)))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class)
                            .hasMessage(expected.getMessage());
                    assertThat(((TechnicalException) error).getTechnicalMessage()).isEqualTo(expected);
                })
                .verify();
    }
}
