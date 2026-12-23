package com.onclass.bootcamp.infrastructure.adapters.persistence.adapter;

import com.onclass.bootcamp.domain.enums.TechnicalMessage;
import com.onclass.bootcamp.domain.exception.TechnicalException;
import com.onclass.bootcamp.domain.model.Bootcamp;
import com.onclass.bootcamp.domain.model.BootcampResumen;
import com.onclass.bootcamp.domain.model.ConsultaBootcamps;
import com.onclass.bootcamp.domain.model.Pagina;
import com.onclass.bootcamp.domain.spi.BootcampPersistencePort;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampCapacidadEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import com.onclass.bootcamp.infrastructure.adapters.persistence.mapper.BootcampEntityMapper;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampPaginaRepository;
import com.onclass.bootcamp.infrastructure.adapters.persistence.repository.BootcampRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.NestedRuntimeException;
import org.springframework.data.domain.Sort;
import org.springframework.data.r2dbc.core.R2dbcEntityOperations;
import org.springframework.data.relational.core.query.Criteria;
import org.springframework.data.relational.core.query.Query;
import org.springframework.stereotype.Component;
import org.springframework.transaction.reactive.TransactionalOperator;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampPersistenceAdapter implements BootcampPersistencePort {

    private static final String BOOTCAMP_ID = "bootcampId";
    private static final String CAPACIDAD_ID = "capacidadId";

    private final BootcampRepository bootcampRepository;
    private final BootcampPaginaRepository bootcampPaginaRepository;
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
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("guardar el bootcamp", error));
    }

    @Override
    public Mono<Pagina<Bootcamp>> findPage(ConsultaBootcamps consulta) {
        return Mono.zip(armarBootcamps(bootcampPaginaRepository.findPage(consulta)),
                        bootcampRepository.count(),
                        (contenido, total) -> new Pagina<>(contenido, consulta.pagina(), consulta.tamanio(), total))
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("listar los bootcamps", error));
    }

    @Override
    public Mono<List<BootcampResumen>> findAllByIds(List<Long> ids) {
        return bootcampRepository.findAllById(ids)
                .map(bootcampEntityMapper::toResumen)
                .collectList()
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("consultar bootcamps por ids", error));
    }

    @Override
    public Mono<Boolean> existsByIdForUpdate(Long id) {
        return bootcampRepository.findIdForUpdate(id)
                .hasElement()
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("buscar el bootcamp", error));
    }

    @Override
    public Mono<List<Long>> findCapacidadIdsExclusivas(Long bootcampId) {
        return bootcampRepository.findCapacidadIdsExclusivas(bootcampId)
                .collectList()
                .onErrorMap(NestedRuntimeException.class,
                        error -> aErrorInterno("buscar las capacidades exclusivas", error));
    }

    @Override
    public Mono<Void> deleteById(Long id) {
        Query asociaciones = Query.query(Criteria.where(BOOTCAMP_ID).is(id));
        return entityOperations.delete(asociaciones, BootcampCapacidadEntity.class)
                .then(Mono.defer(() -> bootcampRepository.deleteById(id)))
                .onErrorMap(NestedRuntimeException.class, error -> aErrorInterno("eliminar el bootcamp", error));
    }

    private Mono<Void> guardarAsociaciones(Long bootcampId, List<Long> capacidadIds) {
        return Flux.fromIterable(bootcampEntityMapper.toAsociaciones(bootcampId, capacidadIds))
                .concatMap(asociacion -> entityOperations.insert(asociacion))
                .then();
    }

    private Mono<List<Bootcamp>> armarBootcamps(Flux<BootcampEntity> bootcamps) {
        return bootcamps
                .collectList()
                .filter(entities -> !entities.isEmpty())
                .flatMap(entities -> buscarAsociaciones(entities)
                        .map(asociaciones -> bootcampEntityMapper.toModels(entities, asociaciones)))
                .defaultIfEmpty(List.of());
    }

    private Mono<List<BootcampCapacidadEntity>> buscarAsociaciones(List<BootcampEntity> bootcamps) {
        List<Long> bootcampIds = bootcamps.stream().map(BootcampEntity::id).toList();
        Query consulta = Query.query(Criteria.where(BOOTCAMP_ID).in(bootcampIds)).sort(Sort.by(CAPACIDAD_ID));
        return entityOperations.select(consulta, BootcampCapacidadEntity.class).collectList();
    }

    private static TechnicalException aErrorInterno(String operacion, NestedRuntimeException error) {
        log.error("Falló la base de datos al {}", operacion, error);
        return new TechnicalException(TechnicalMessage.INTERNAL_ERROR);
    }
}
