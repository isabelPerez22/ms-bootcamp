package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampUseCaseTest {

    private static final long ID_GENERADO = 10L;
    private static final Bootcamp BOOTCAMP_VALIDO = Bootcamp.builder()
            .nombre("Bootcamp Backend")
            .descripcion("Formación en servicios reactivos")
            .fechaLanzamiento(LocalDate.of(2027, 2, 1))
            .duracionSemanas(12)
            .capacidadIds(List.of(1L, 2L))
            .build();

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private CapacidadClientPort capacidadClientPort;

    @Mock
    private TransaccionPort transaccionPort;

    @Mock
    private ReporteClientPort reporteClientPort;

    private BootcampUseCase useCase;

    @BeforeEach
    void setUp() {
        useCase = new BootcampUseCase(
                bootcampPersistencePort, capacidadClientPort, transaccionPort, reporteClientPort);
    }

    @Test
    void registrarBootcamp_conDatosValidos_guardaYRetornaElBootcampConId() {
        // Given
        simularCapacidadesExistentes(1L, 2L);
        simularGuardado();

        // When / Then
        StepVerifier.create(useCase.registrarBootcamp(BOOTCAMP_VALIDO))
                .expectNext(BOOTCAMP_VALIDO.toBuilder().id(ID_GENERADO).build())
                .verifyComplete();
        verify(bootcampPersistencePort).save(BOOTCAMP_VALIDO);
    }

    @Test
    void registrarBootcamp_conDatosValidos_enviaElReporteConLasCapacidadesYaConsultadas() {
        // Given
        simularCapacidadesExistentes(1L, 2L);
        simularGuardado();

        // When
        verificarRegistroExitoso(BOOTCAMP_VALIDO);

        // Then
        verify(reporteClientPort).enviarReporte(new BootcampDetalle(ID_GENERADO, BOOTCAMP_VALIDO.nombre(),
                BOOTCAMP_VALIDO.descripcion(), BOOTCAMP_VALIDO.fechaLanzamiento(), BOOTCAMP_VALIDO.duracionSemanas(),
                List.of(crearCapacidad(1L), crearCapacidad(2L))));
        verify(capacidadClientPort).findAllByIds(BOOTCAMP_VALIDO.capacidadIds());
        verifyNoMoreInteractions(capacidadClientPort);
    }

    @Test
    void registrarBootcamp_cuandoFallaElGuardado_propagaElErrorYNoEnviaElReporte() {
        // Given
        TechnicalException fallo = new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
        simularCapacidadesExistentes(1L, 2L);
        when(bootcampPersistencePort.save(any())).thenReturn(Mono.error(fallo));

        // When / Then
        StepVerifier.create(useCase.registrarBootcamp(BOOTCAMP_VALIDO))
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(fallo))
                .verify();
        verifyNoInteractions(reporteClientPort);
    }

    @ParameterizedTest
    @ValueSource(ints = {Bootcamp.MINIMO_CAPACIDADES, Bootcamp.MAXIMO_CAPACIDADES})
    void registrarBootcamp_conCantidadDeCapacidadesEnElLimite_guardaElBootcamp(int cantidad) {
        // Given
        List<Long> ids = crearIds(cantidad);
        simularCapacidadesExistentes(ids.toArray(Long[]::new));
        simularGuardado();

        // When / Then
        verificarRegistroExitoso(BOOTCAMP_VALIDO.toBuilder().capacidadIds(ids).build());
    }

    @Test
    void registrarBootcamp_conTextosYDuracionEnElLimite_guardaElBootcamp() {
        // Given
        simularCapacidadesExistentes(1L, 2L);
        simularGuardado();

        // When / Then
        verificarRegistroExitoso(BOOTCAMP_VALIDO.toBuilder()
                .nombre("n".repeat(Bootcamp.LONGITUD_MAXIMA_NOMBRE))
                .descripcion("d".repeat(Bootcamp.LONGITUD_MAXIMA_DESCRIPCION))
                .duracionSemanas(Bootcamp.MINIMO_SEMANAS)
                .build());
    }

    @Test
    void registrarBootcamp_conEspaciosAlrededorDeLosTextos_losRecortaAntesDeGuardar() {
        // Given
        simularCapacidadesExistentes(1L, 2L);
        simularGuardado();

        // When
        verificarRegistroExitoso(BOOTCAMP_VALIDO.toBuilder()
                .nombre("  " + BOOTCAMP_VALIDO.nombre() + " ")
                .descripcion(" " + BOOTCAMP_VALIDO.descripcion() + "  ")
                .build());

        // Then
        verify(bootcampPersistencePort).save(BOOTCAMP_VALIDO);
    }

    @Test
    void registrarBootcamp_sinBootcamp_fallaConSolicitudInvalida() {
        verificarRechazo(null, TechnicalMessage.INVALID_REQUEST);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void registrarBootcamp_sinNombre_fallaPorNombreInvalido(String nombre) {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().nombre(nombre).build(), TechnicalMessage.INVALID_NOMBRE);
    }

    @Test
    void registrarBootcamp_conNombreMuyLargo_fallaPorNombreInvalido() {
        String nombre = "n".repeat(Bootcamp.LONGITUD_MAXIMA_NOMBRE + 1);
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().nombre(nombre).build(), TechnicalMessage.INVALID_NOMBRE);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void registrarBootcamp_sinDescripcion_fallaPorDescripcionInvalida(String descripcion) {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().descripcion(descripcion).build(),
                TechnicalMessage.INVALID_DESCRIPCION);
    }

    @Test
    void registrarBootcamp_conDescripcionMuyLarga_fallaPorDescripcionInvalida() {
        String descripcion = "d".repeat(Bootcamp.LONGITUD_MAXIMA_DESCRIPCION + 1);
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().descripcion(descripcion).build(),
                TechnicalMessage.INVALID_DESCRIPCION);
    }

    @Test
    void registrarBootcamp_sinFecha_fallaPorFechaInvalida() {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().fechaLanzamiento(null).build(), TechnicalMessage.INVALID_FECHA);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, -1})
    void registrarBootcamp_sinDuracionPositiva_fallaPorDuracionInvalida(Integer duracion) {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().duracionSemanas(duracion).build(),
                TechnicalMessage.INVALID_DURACION);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void registrarBootcamp_sinCapacidades_fallaPorMinimoDeCapacidades(List<Long> ids) {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().capacidadIds(ids).build(), TechnicalMessage.CAPACIDADES_MIN);
    }

    @Test
    void registrarBootcamp_conCincoCapacidades_fallaPorMaximoDeCapacidades() {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().capacidadIds(crearIds(Bootcamp.MAXIMO_CAPACIDADES + 1)).build(),
                TechnicalMessage.CAPACIDADES_MAX);
    }

    @Test
    void registrarBootcamp_conCapacidadesRepetidas_fallaPorDuplicadas() {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().capacidadIds(List.of(1L, 1L)).build(),
                TechnicalMessage.CAPACIDADES_DUPLICADAS);
    }

    @Test
    void registrarBootcamp_conUnIdNulo_fallaConSolicitudInvalida() {
        verificarRechazo(BOOTCAMP_VALIDO.toBuilder().capacidadIds(Arrays.asList(1L, null)).build(),
                TechnicalMessage.INVALID_REQUEST);
    }

    @Test
    void registrarBootcamp_conCapacidadesInexistentes_indicaCualesYNoGuarda() {
        // Given
        simularCapacidadesExistentes(1L);
        Bootcamp bootcamp = BOOTCAMP_VALIDO.toBuilder().capacidadIds(List.of(98L, 1L, 99L)).build();

        // When / Then
        StepVerifier.create(useCase.registrarBootcamp(bootcamp))
                .expectErrorSatisfies(error -> {
                    verificarErrorDeNegocio(error, TechnicalMessage.CAPACIDAD_NOT_FOUND);
                    assertThat(error).hasMessage(TechnicalMessage.CAPACIDAD_NOT_FOUND.getMessage() + ": 98, 99");
                })
                .verify();
        verifyNoInteractions(bootcampPersistencePort, reporteClientPort);
    }

    @Test
    void registrarBootcamp_conServicioDeCapacidadesCaido_propagaElErrorYNoGuarda() {
        // Given
        TechnicalException caida = new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        when(capacidadClientPort.findAllByIds(any())).thenReturn(Mono.error(caida));

        // When / Then
        StepVerifier.create(useCase.registrarBootcamp(BOOTCAMP_VALIDO))
                .expectErrorSatisfies(error -> assertThat(error).isSameAs(caida))
                .verify();
        verifyNoInteractions(bootcampPersistencePort, reporteClientPort);
    }

    private void verificarRegistroExitoso(Bootcamp bootcamp) {
        StepVerifier.create(useCase.registrarBootcamp(bootcamp))
                .assertNext(guardado -> assertThat(guardado.id()).isEqualTo(ID_GENERADO))
                .verifyComplete();
    }

    /** Un dato inválido se rechaza sin consultar a ms-capacidad ni guardar. */
    private void verificarRechazo(Bootcamp bootcamp, TechnicalMessage esperado) {
        StepVerifier.create(useCase.registrarBootcamp(bootcamp))
                .expectErrorSatisfies(error -> verificarErrorDeNegocio(error, esperado))
                .verify();
        verifyNoInteractions(capacidadClientPort, bootcampPersistencePort, reporteClientPort);
    }

    private static void verificarErrorDeNegocio(Throwable error, TechnicalMessage esperado) {
        assertThat(error).isInstanceOf(BusinessException.class);
        assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
    }

    private void simularCapacidadesExistentes(Long... ids) {
        when(capacidadClientPort.findAllByIds(any())).thenReturn(Mono.just(
                Stream.of(ids).map(BootcampUseCaseTest::crearCapacidad).toList()));
    }

    private static Capacidad crearCapacidad(Long id) {
        return new Capacidad(id, "Capacidad " + id, List.of(new Tecnologia(id * 10, "Tecnología " + id * 10)));
    }

    private void simularGuardado() {
        when(bootcampPersistencePort.save(any())).thenAnswer(invocacion ->
                Mono.just(invocacion.<Bootcamp>getArgument(0).toBuilder().id(ID_GENERADO).build()));
    }

    private static List<Long> crearIds(int cantidad) {
        return LongStream.rangeClosed(1, cantidad).boxed().toList();
    }
}
