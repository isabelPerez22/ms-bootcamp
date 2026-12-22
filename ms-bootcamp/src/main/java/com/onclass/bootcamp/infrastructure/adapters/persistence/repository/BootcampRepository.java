package com.onclass.bootcamp.infrastructure.adapters.persistence.repository;

import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface BootcampRepository extends R2dbcRepository<BootcampEntity, Long> {

    @Query("SELECT id FROM bootcamps WHERE id = :id FOR UPDATE")
    Mono<Long> findIdForUpdate(Long id);

    @Query("""
            SELECT propia.capacidad_id
            FROM bootcamp_capacidad propia
            WHERE propia.bootcamp_id = :bootcampId
              AND NOT EXISTS (
                SELECT 1
                FROM bootcamp_capacidad ajena
                WHERE ajena.capacidad_id = propia.capacidad_id
                  AND ajena.bootcamp_id <> propia.bootcamp_id)
            ORDER BY propia.capacidad_id
            """)
    Flux<Long> findCapacidadIdsExclusivas(Long bootcampId);
}
