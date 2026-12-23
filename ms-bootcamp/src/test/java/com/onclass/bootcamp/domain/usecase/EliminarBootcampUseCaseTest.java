package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import reactor.test.publisher.PublisherProbe;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EliminarBootcampUseCaseTest {

    private static final long ID = 10L;
    private static final List<Long> EXCLUSIVAS = List.of(1L, 2L);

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
        when(transaccionPort.ejecutar(ArgumentMatchers.<Mono<Void>>any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void eliminarBootcamp_conCapacidadesExclusivas_borraElBootcampYLuegoEnviaSoloLasExclusivas() {
        // Given
        PublisherProbe<Void> borrado = PublisherProbe.empty();
        PublisherProbe<Void> llamada = PublisherProbe.empty();
        simularBootcampExistente(EXCLUSIVAS);
        when(bootcampPersistencePort.deleteById(ID)).thenReturn(borrado.mono());
        when(capacidadClientPort.deleteAllByIds(EXCLUSIVAS)).thenReturn(llamada.mono());

        // When
        StepVerifier.create(bootcampUseCase.eliminarBootcamp(ID)).verifyComplete();

        // Then
        borrado.assertWasSubscribed();
        llamada.assertWasSubscribed();
        InOrder orden = inOrder(bootcampPersistencePort, capacidadClientPort);
        orden.verify(bootcampPersistencePort).existsByIdForUpdate(ID);
        orden.verify(bootcampPersistencePort).findCapacidadIdsExclusivas(ID);
        orden.verify(bootcampPersistencePort).deleteById(ID);
        orden.verify(capacidadClientPort).deleteAllByIds(EXCLUSIVAS);
    }

    @Test
    void eliminarBootcamp_sinCapacidadesExclusivas_borraElBootcampSinLlamarAlServicio() {
        // Given
        PublisherProbe<Void> borrado = PublisherProbe.empty();
        simularBootcampExistente(List.of());
        when(bootcampPersistencePort.deleteById(ID)).thenReturn(borrado.mono());

        // When / Then
        StepVerifier.create(bootcampUseCase.eliminarBootcamp(ID)).verifyComplete();
        borrado.assertWasSubscribed();
        verifyNoInteractions(capacidadClientPort);
    }

    @Test
    void eliminarBootcamp_inexistente_fallaConNoEncontradoSinBorrarNada() {
        // Given
        when(bootcampPersistencePort.existsByIdForUpdate(ID)).thenReturn(Mono.just(false));

        // When / Then
        StepVerifier.create(bootcampUseCase.eliminarBootcamp(ID))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.BOOTCAMP_NOT_FOUND);
                })
                .verify();
        verify(bootcampPersistencePort, never()).deleteById(anyLong());
        verifyNoInteractions(capacidadClientPort);
    }

    @Test
    void eliminarBootcamp_conServicioDeCapacidadesCaido_emiteElErrorDentroDeLaTransaccion() {
        // Given
        TechnicalException caida = new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        simularBootcampExistente(EXCLUSIVAS);
        when(bootcampPersistencePort.deleteById(ID)).thenReturn(Mono.empty());
        when(capacidadClientPort.deleteAllByIds(EXCLUSIVAS)).thenReturn(Mono.error(caida));
        List<Throwable> erroresEnLaTransaccion = new ArrayList<>();
        when(transaccionPort.ejecutar(ArgumentMatchers.<Mono<Void>>any())).thenAnswer(invocacion ->
                invocacion.<Mono<Void>>getArgument(0).doOnError(erroresEnLaTransaccion::add));

        // When / Then
        StepVerifier.create(bootcampUseCase.eliminarBootcamp(ID))
                .expectErrorMatches(caida::equals)
                .verify();
        assertThat(erroresEnLaTransaccion).containsExactly(caida);
    }

    @Test
    void eliminarBootcamp_cuandoFallaElBorradoLocal_noLlamaAlServicio() {
        // Given
        TechnicalException falla = new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
        simularBootcampExistente(EXCLUSIVAS);
        when(bootcampPersistencePort.deleteById(ID)).thenReturn(Mono.error(falla));

        // When / Then
        StepVerifier.create(bootcampUseCase.eliminarBootcamp(ID))
                .expectErrorMatches(falla::equals)
                .verify();
        verifyNoInteractions(capacidadClientPort);
    }

    private void simularBootcampExistente(List<Long> exclusivas) {
        when(bootcampPersistencePort.existsByIdForUpdate(ID)).thenReturn(Mono.just(true));
        when(bootcampPersistencePort.findCapacidadIdsExclusivas(ID)).thenReturn(Mono.just(exclusivas));
    }
}
