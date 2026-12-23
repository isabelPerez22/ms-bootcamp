package com.onclass.bootcamp.infrastructure.adapters.persistence.adapter;

import com.onclass.bootcamp.domain.enums.CampoOrden;
import com.onclass.bootcamp.domain.enums.DireccionOrden;
import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.mapper.BootcampEntityMapper;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampPaginaRepository;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Query;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampPersistenceAdapterTest {

    private static final long ID_GENERADO = 10L;
    private static final String NOMBRE = "Bootcamp Backend";
    private static final String DESCRIPCION = "Formación en servicios reactivos";
    private static final LocalDate FECHA = LocalDate.of(2027, 2, 1);
    private static final int SEMANAS = 12;
    private static final List<Long> CAPACIDADES = List.of(1L, 2L);
    private static final Bootcamp BOOTCAMP_NUEVO =
            new Bootcamp(null, NOMBRE, DESCRIPCION, FECHA, SEMANAS, CAPACIDADES);
    private static final DataAccessResourceFailureException SIN_CONEXION =
            new DataAccessResourceFailureException("sin conexión");
    private static final ConsultaBootcamps CONSULTA =
            new ConsultaBootcamps(0, 10, CampoOrden.NOMBRE, DireccionOrden.ASCENDENTE);

    @Mock
    private BootcampRepository bootcampRepository;

    @Mock
    private BootcampPaginaRepository bootcampPaginaRepository;

    @Mock
    private R2dbcEntityOperations entityOperations;

    @Mock
    private TransactionalOperator transactionalOperator;

    private BootcampPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new BootcampPersistenceAdapter(
                bootcampRepository, bootcampPaginaRepository, entityOperations,
                new BootcampEntityMapper(), transactionalOperator);
    }

    @Test
    void save_conBootcampNuevo_guardaSusAsociacionesYRetornaElModeloConId() {
        // Given
        simularTransaccion();
        simularBootcampGuardado();
        when(entityOperations.insert(any(BootcampCapacidadEntity.class)))
                .thenAnswer(invocacion -> Mono.just(invocacion.getArgument(0)));

        // When / Then
        StepVerifier.create(adapter.save(BOOTCAMP_NUEVO))
                .expectNext(new Bootcamp(ID_GENERADO, NOMBRE, DESCRIPCION, FECHA, SEMANAS, CAPACIDADES))
                .verifyComplete();
        CAPACIDADES.forEach(capacidadId ->
                verify(entityOperations).insert(new BootcampCapacidadEntity(ID_GENERADO, capacidadId)));
    }

    @Test
    void save_cuandoFallaElGuardadoDelBootcamp_fallaConErrorInternoSinGuardarAsociaciones() {
        // Given
        simularTransaccion();
        when(bootcampRepository.save(any())).thenReturn(Mono.error(new DataIntegrityViolationException("not null")));

        // When / Then
        verificarErrorInterno(adapter.save(BOOTCAMP_NUEVO));
        verifyNoInteractions(entityOperations);
    }

    @Test
    void save_cuandoFallaUnaAsociacion_fallaConErrorInterno() {
        // Given
        simularTransaccion();
        simularBootcampGuardado();
        when(entityOperations.insert(any(BootcampCapacidadEntity.class)))
                .thenReturn(Mono.error(new DataIntegrityViolationException("fk")));

        // When / Then
        verificarErrorInterno(adapter.save(BOOTCAMP_NUEVO));
    }

    @Test
    void save_cuandoNoSePuedeAbrirLaTransaccion_fallaConErrorInterno() {
        // Given
        simularBootcampGuardado();
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Bootcamp>>any()))
                .thenReturn(Mono.error(new CannotCreateTransactionException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.save(BOOTCAMP_NUEVO));
    }

    @Test
    void findPage_conResultados_retornaLosBootcampsEnOrdenConSusCapacidades() {
        // Given
        simularEntidadesDeLaPagina(new BootcampEntity(20L, "A", DESCRIPCION, FECHA, SEMANAS),
                new BootcampEntity(10L, "B", DESCRIPCION, FECHA, SEMANAS));
        when(bootcampRepository.count()).thenReturn(Mono.just(7L));
        when(entityOperations.select(any(Query.class), eq(BootcampCapacidadEntity.class))).thenReturn(Flux.just(
                new BootcampCapacidadEntity(10L, 1L), new BootcampCapacidadEntity(20L, 1L),
                new BootcampCapacidadEntity(20L, 2L)));

        // When / Then
        StepVerifier.create(adapter.findPage(CONSULTA))
                .expectNext(new Pagina<>(List.of(
                        new Bootcamp(20L, "A", DESCRIPCION, FECHA, SEMANAS, List.of(1L, 2L)),
                        new Bootcamp(10L, "B", DESCRIPCION, FECHA, SEMANAS, List.of(1L))), 0, 10, 7))
                .verifyComplete();
        verify(entityOperations, times(1)).select(any(Query.class), eq(BootcampCapacidadEntity.class));
    }

    @Test
    void findPage_sinResultados_retornaPaginaVaciaSinConsultarAsociaciones() {
        // Given
        simularEntidadesDeLaPagina();
        when(bootcampRepository.count()).thenReturn(Mono.just(0L));

        // When / Then
        StepVerifier.create(adapter.findPage(CONSULTA))
                .expectNext(new Pagina<>(List.of(), 0, 10, 0))
                .verifyComplete();
        verifyNoInteractions(entityOperations);
    }

    @Test
    void findPage_cuandoFallaLaBaseDeDatos_fallaConErrorInterno() {
        // Given
        simularEntidadesDeLaPagina();
        when(bootcampRepository.count()).thenReturn(Mono.error(new DataAccessResourceFailureException("sin conexión")));

        // When / Then
        verificarErrorInterno(adapter.findPage(CONSULTA));
    }

    @Test
    void findAllByIds_retornaLosEncontradosConUnaSolaConsulta() {
        // Given
        List<Long> ids = List.of(ID_GENERADO, 99L);
        when(bootcampRepository.findAllById(ids))
                .thenReturn(Flux.just(new BootcampEntity(ID_GENERADO, NOMBRE, DESCRIPCION, FECHA, SEMANAS)));

        // When / Then
        StepVerifier.create(adapter.findAllByIds(ids))
                .expectNext(List.of(new BootcampResumen(ID_GENERADO, NOMBRE, FECHA, SEMANAS)))
                .verifyComplete();
        verify(bootcampRepository, times(1)).findAllById(ids);
        verifyNoMoreInteractions(bootcampRepository, bootcampPaginaRepository, entityOperations);
    }

    @Test
    void findAllByIds_cuandoFallaLaBaseDeDatos_fallaConErrorInterno() {
        // Given
        List<Long> ids = List.of(ID_GENERADO);
        when(bootcampRepository.findAllById(ids)).thenReturn(Flux.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.findAllByIds(ids));
    }

    @Test
    void existsByIdForUpdate_indicaSiSeEncontroElBootcamp() {
        // Given
        when(bootcampRepository.findIdForUpdate(ID_GENERADO)).thenReturn(Mono.just(ID_GENERADO));
        when(bootcampRepository.findIdForUpdate(99L)).thenReturn(Mono.empty());

        // When / Then
        StepVerifier.create(adapter.existsByIdForUpdate(ID_GENERADO)).expectNext(true).verifyComplete();
        StepVerifier.create(adapter.existsByIdForUpdate(99L)).expectNext(false).verifyComplete();
    }

    @Test
    void existsByIdForUpdate_cuandoFallaLaBaseDeDatos_fallaConErrorInterno() {
        // Given
        when(bootcampRepository.findIdForUpdate(ID_GENERADO)).thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.existsByIdForUpdate(ID_GENERADO));
    }

    @Test
    void findCapacidadIdsExclusivas_sinResultados_retornaListaVacia() {
        // Given
        when(bootcampRepository.findCapacidadIdsExclusivas(ID_GENERADO)).thenReturn(Flux.empty());

        // When / Then
        StepVerifier.create(adapter.findCapacidadIdsExclusivas(ID_GENERADO)).expectNext(List.of()).verifyComplete();
    }

    @Test
    void findCapacidadIdsExclusivas_cuandoFallaLaBaseDeDatos_fallaConErrorInterno() {
        // Given
        when(bootcampRepository.findCapacidadIdsExclusivas(ID_GENERADO)).thenReturn(Flux.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.findCapacidadIdsExclusivas(ID_GENERADO));
    }

    @Test
    void deleteById_borraLasAsociacionesAntesQueElBootcamp() {
        // Given
        when(entityOperations.delete(any(Query.class), eq(BootcampCapacidadEntity.class))).thenReturn(Mono.just(2L));
        when(bootcampRepository.deleteById(ID_GENERADO)).thenReturn(Mono.empty());

        // When / Then
        StepVerifier.create(adapter.deleteById(ID_GENERADO)).verifyComplete();
        InOrder orden = inOrder(entityOperations, bootcampRepository);
        orden.verify(entityOperations).delete(any(Query.class), eq(BootcampCapacidadEntity.class));
        orden.verify(bootcampRepository).deleteById(ID_GENERADO);
    }

    @Test
    void deleteById_cuandoFallaElBorradoDeAsociaciones_fallaConErrorInternoSinBorrarElBootcamp() {
        // Given
        when(entityOperations.delete(any(Query.class), eq(BootcampCapacidadEntity.class)))
                .thenReturn(Mono.error(SIN_CONEXION));

        // When / Then
        verificarErrorInterno(adapter.deleteById(ID_GENERADO));
        verifyNoInteractions(bootcampRepository);
    }

    private void simularEntidadesDeLaPagina(BootcampEntity... entities) {
        when(bootcampPaginaRepository.findPage(CONSULTA)).thenReturn(Flux.just(entities));
    }

    private void simularTransaccion() {
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Bootcamp>>any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private void simularBootcampGuardado() {
        when(bootcampRepository.save(new BootcampEntity(null, NOMBRE, DESCRIPCION, FECHA, SEMANAS)))
                .thenReturn(Mono.just(new BootcampEntity(ID_GENERADO, NOMBRE, DESCRIPCION, FECHA, SEMANAS)));
    }

    private static void verificarErrorInterno(Mono<?> resultado) {
        StepVerifier.create(resultado)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }
}
