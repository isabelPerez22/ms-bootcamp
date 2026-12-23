package com.onclass.bootcamp.domain.usecase;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.BusinessException;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampDetalle;
import com.onclass.bootcamp.domain.model.Capacidad;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.domain.model.Tecnologia;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.domain.spi.CapacidadClientPort;
import com.onclass.bootcamp.domain.spi.ReporteClientPort;
import com.onclass.bootcamp.domain.spi.TransaccionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListarBootcampsUseCaseTest {

    private static final int TAMANIO = 10;
    private static final LocalDate FECHA = LocalDate.of(2027, 2, 1);
    private static final int SEMANAS = 12;
    private static final ConsultaBootcamps CONSULTA = consulta(0, TAMANIO);
    private static final Capacidad APIS = new Capacidad(1L, "APIs", List.of(new Tecnologia(1L, "Tecnología")));
    private static final Capacidad PRUEBAS = new Capacidad(2L, "Pruebas", List.of(new Tecnologia(2L, "Tecnología")));
    private static final Capacidad DATOS = new Capacidad(3L, "Datos", List.of(new Tecnologia(3L, "Tecnología")));
    private static final Capacidad INTERFACES = new Capacidad(4L, "Interfaces", List.of(new Tecnologia(4L, "Tecnología")));
    private static final Bootcamp BACKEND =
            new Bootcamp(20L, "Backend", "Servicios", FECHA, SEMANAS, List.of(1L, 2L, 3L));
    private static final Bootcamp FULLSTACK =
            new Bootcamp(10L, "Fullstack", "Web", FECHA, SEMANAS, List.of(1L, 3L, 4L));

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
    void listarBootcamps_conResultados_armaLaPaginaConLasCapacidadesEnElOrdenRecibido() {
        // Given
        simularPagina(List.of(BACKEND, FULLSTACK), 2);
        // El servicio responde en otro orden, que no debe alterar el de la página
        simularCapacidades(List.of(INTERFACES, DATOS, PRUEBAS, APIS));

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .expectNext(new Pagina<>(List.of(
                        new BootcampDetalle(20L, "Backend", "Servicios", FECHA, SEMANAS, List.of(APIS, PRUEBAS, DATOS)),
                        new BootcampDetalle(10L, "Fullstack", "Web", FECHA, SEMANAS, List.of(APIS, DATOS, INTERFACES))),
                        0, TAMANIO, 2))
                .verifyComplete();
    }

    @Test
    void listarBootcamps_conCapacidadesCompartidas_llamaUnaSolaVezAlServicioConIdsSinRepetir() {
        // Given
        simularPagina(List.of(BACKEND, FULLSTACK), 2);
        simularCapacidades(List.of(APIS, PRUEBAS, DATOS, INTERFACES));

        // When
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .expectNextCount(1)
                .verifyComplete();

        // Then
        verify(capacidadClientPort, times(1)).findAllByIds(anyList());
        verify(capacidadClientPort).findAllByIds(List.of(1L, 2L, 3L, 4L));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "10, 1", "11, 2", "20, 2", "21, 3"})
    void listarBootcamps_calculaElTotalDePaginasRedondeandoHaciaArriba(long totalElementos, long totalPaginas) {
        // Given
        simularPagina(List.of(), totalElementos);

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .assertNext(pagina -> assertThat(pagina.totalPaginas()).isEqualTo(totalPaginas))
                .verifyComplete();
    }

    @Test
    void listarBootcamps_conPaginaVacia_retornaContenidoVacioSinLlamarAlServicio() {
        // Given
        simularPagina(List.of(), 0);

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .expectNext(new Pagina<>(List.of(), 0, TAMANIO, 0))
                .verifyComplete();
        verifyNoInteractions(capacidadClientPort);
    }

    @Test
    void listarBootcamps_conCapacidadQueYaNoExiste_laOmiteDelBootcamp() {
        // Given
        simularPagina(List.of(BACKEND), 1);
        simularCapacidades(List.of(APIS, DATOS));

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .assertNext(pagina -> assertThat(pagina.contenido().get(0).capacidades())
                        .containsExactly(APIS, DATOS))
                .verifyComplete();
    }

    @Test
    void listarBootcamps_conServicioDeCapacidadesCaido_propagaElError() {
        // Given
        TechnicalException servicioCaido = new TechnicalException(TechnicalMessage.CAPACIDAD_SERVICE_ERROR);
        simularPagina(List.of(BACKEND), 1);
        when(capacidadClientPort.findAllByIds(anyList())).thenReturn(Mono.error(servicioCaido));

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(CONSULTA))
                .expectErrorMatches(servicioCaido::equals)
                .verify();
    }

    @ParameterizedTest
    @ValueSource(ints = {ConsultaBootcamps.TAMANIO_MINIMO, ConsultaBootcamps.TAMANIO_MAXIMO})
    void listarBootcamps_conTamanioEnElLimite_consultaLaPagina(int tamanio) {
        // Given
        ConsultaBootcamps consulta = consulta(0, tamanio);
        when(bootcampPersistencePort.findPage(consulta))
                .thenReturn(Mono.just(new Pagina<>(List.of(), 0, tamanio, 0)));

        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(consulta))
                .expectNextCount(1)
                .verifyComplete();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {ConsultaBootcamps.TAMANIO_MINIMO - 1, ConsultaBootcamps.TAMANIO_MAXIMO + 1})
    void listarBootcamps_conTamanioInvalido_fallaConPaginacionInvalida(Integer tamanio) {
        verificarFallaSinLlamarPuertos(consulta(0, tamanio), TechnicalMessage.INVALID_PAGINACION);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = ConsultaBootcamps.PAGINA_MINIMA - 1)
    void listarBootcamps_conPaginaInvalida_fallaConPaginacionInvalida(Integer pagina) {
        verificarFallaSinLlamarPuertos(consulta(pagina, TAMANIO), TechnicalMessage.INVALID_PAGINACION);
    }

    @Test
    void listarBootcamps_sinCampoDeOrdenReconocido_fallaConOrdenInvalido() {
        verificarFallaSinLlamarPuertos(
                new ConsultaBootcamps(0, TAMANIO, null, DireccionOrden.ASCENDENTE), TechnicalMessage.INVALID_ORDEN);
    }

    @Test
    void listarBootcamps_sinDireccionReconocida_fallaConOrdenInvalido() {
        verificarFallaSinLlamarPuertos(
                new ConsultaBootcamps(0, TAMANIO, CampoOrden.NOMBRE, null), TechnicalMessage.INVALID_ORDEN);
    }

    private void verificarFallaSinLlamarPuertos(ConsultaBootcamps consulta, TechnicalMessage esperado) {
        // When / Then
        StepVerifier.create(bootcampUseCase.listarBootcamps(consulta))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(BusinessException.class);
                    assertThat(((BusinessException) error).getTechnicalMessage()).isEqualTo(esperado);
                })
                .verify();
        verifyNoInteractions(bootcampPersistencePort, capacidadClientPort);
    }

    private void simularPagina(List<Bootcamp> bootcamps, long totalElementos) {
        when(bootcampPersistencePort.findPage(CONSULTA))
                .thenReturn(Mono.just(new Pagina<>(bootcamps, 0, TAMANIO, totalElementos)));
    }

    private void simularCapacidades(List<Capacidad> capacidades) {
        when(capacidadClientPort.findAllByIds(anyList())).thenReturn(Mono.just(capacidades));
    }

    private static ConsultaBootcamps consulta(Integer pagina, Integer tamanio) {
        return new ConsultaBootcamps(pagina, tamanio, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE);
    }
}
