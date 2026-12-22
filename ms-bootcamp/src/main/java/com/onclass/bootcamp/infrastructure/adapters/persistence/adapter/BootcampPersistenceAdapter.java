package com.onclass.bootcamp.infrastructure.adapters.persistence.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.infrastructure.adapters.persistence.mapper.BootcampEntityMapper;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedRuntimeException;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampPersistenceAdapter implements BootcampPersistencePort {

    private final BootcampRepository bootcampRepository;
    private final R2dbcEntityOperations entityOperations;
    private final BootcampEntityMapper bootcampEntityMapper;
    private final TransactionalOperator transactionalOperator;

    @Override
    public Mono<Bootcamp> save(Bootcamp bootcamp) {
        return bootcampRepository.save(bootcampEntityMapper.toEntity(bootcamp))
                .flatMap(entity -> guardarAsociaciones(entity.id(), bootcamp.capacidadIds())
                        .thenReturn(bootcampEntityMapper.toModel(entity, bootcamp.capacidadIds())))
                .as(transactionalOperator::transactional)
                // Base común de los errores de acceso a datos y de transacción de Spring
                .onErrorMap(NestedRuntimeException.class, BootcampPersistenceAdapter::aErrorInterno);
    }

    private Mono<Void> guardarAsociaciones(Long bootcampId, List<Long> capacidadIds) {
        return Flux.fromIterable(bootcampEntityMapper.toAsociaciones(bootcampId, capacidadIds))
                .concatMap(asociacion -> entityOperations.insert(asociacion))
                .then();
    }

    private static TechnicalException aErrorInterno(NestedRuntimeException error) {
        log.error("Falló la base de datos al guardar el bootcamp", error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
