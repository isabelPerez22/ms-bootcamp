package com.onclass.bootcamp.infrastructure.adapters.persistence.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.mapper.BootcampEntityMapper;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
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

    @Mock
    private BootcampRepository bootcampRepository;

    @Mock
    private R2dbcEntityOperations entityOperations;

    @Mock
    private TransactionalOperator transactionalOperator;

    private BootcampPersistenceAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new BootcampPersistenceAdapter(
                bootcampRepository, entityOperations, new BootcampEntityMapper(), transactionalOperator);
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

    private void simularTransaccion() {
        when(transactionalOperator.transactional(ArgumentMatchers.<Mono<Bootcamp>>any()))
                .thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    private void simularBootcampGuardado() {
        when(bootcampRepository.save(new BootcampEntity(null, NOMBRE, DESCRIPCION, FECHA, SEMANAS)))
                .thenReturn(Mono.just(new BootcampEntity(ID_GENERADO, NOMBRE, DESCRIPCION, FECHA, SEMANAS)));
    }

    private static void verificarErrorInterno(Mono<Bootcamp> resultado) {
        StepVerifier.create(resultado)
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(TechnicalException.class);
                    assertThat(((TechnicalException) error).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INTERNAL_ERROR);
                })
                .verify();
    }
}
