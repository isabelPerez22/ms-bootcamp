package com.onclass.bootcamp.domain.exception;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessExceptionTest {

    @Test
    void exponeElTechnicalMessageYUsaSuMensaje() {
        TechnicalMessage expected = TechnicalMessage.BOOTCAMP_ALREADY_EXISTS;

        StepVerifier.create(Mono.error(new BusinessException(expected)))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class)
                            .hasMessage(expected.getMessage());
                    assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(expected);
                })
                .verify();
    }
}
