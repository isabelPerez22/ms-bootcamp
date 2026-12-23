package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultarBootcampsPorIdsUseCaseTest {

    private static final List<Long> IDS = List.of(1L, 2L);
    private static final BootcampResumen BACKEND =
            new BootcampResumen(1L, "Backend", LocalDate.of(2027, 2, 1), 12);

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private CapacidadClientPort capacidadClientPort;

    @Mock
    private TransaccionPort transaccionPort;

    @Mock
    private ReporteClientPort reporteClientPort;

    private BootcampUseCase bootcampUseCase;

    @BeforeEach
    void setUp() {
        bootcampUseCase = new BootcampUseCase(
                bootcampPersistencePort, capacidadClientPort, transaccionPort, reporteClientPort);
    }

    @Test
    void consultarBootcampsPorIds_conAlgunIdInexistente_retornaSoloLosEncontradosSinConsultarCapacidades() {
        // Given
        when(bootcampPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of(BACKEND)));

        // When / Then
        StepVerifier.create(bootcampUseCase.consultarBootcampsPorIds(IDS))
                .expectNext(List.of(BACKEND))
                .verifyComplete();
        verifyNoInteractions(capacidadClientPort);
    }

    @Test
    void consultarBootcampsPorIds_sinCoincidencias_retornaListaVacia() {
        // Given
        when(bootcampPersistencePort.findAllByIds(IDS)).thenReturn(Mono.just(List.of()));

        // When / Then
        StepVerifier.create(bootcampUseCase.consultarBootcampsPorIds(IDS))
                .expectNext(List.of())
                .verifyComplete();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @MethodSource("idsConNulos")
    void consultarBootcampsPorIds_conIdsInvalidos_fallaSinConsultarLaPersistencia(List<Long> ids) {
        // When / Then
        StepVerifier.create(bootcampUseCase.consultarBootcampsPorIds(ids))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INVALID_IDS);
                })
                .verify();
        verifyNoInteractions(bootcampPersistencePort);
    }

    @Test
    void consultarBootcampsPorIds_cuandoFallaLaPersistencia_propagaElError() {
        // Given
        TechnicalException falla = new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
        when(bootcampPersistencePort.findAllByIds(IDS)).thenReturn(Mono.error(falla));

        // When / Then
        StepVerifier.create(bootcampUseCase.consultarBootcampsPorIds(IDS))
                .expectErrorMatches(falla::equals)
                .verify();
    }

    private static Stream<List<Long>> idsConNulos() {
        return Stream.of(Arrays.asList(1L, null));
    }
}
