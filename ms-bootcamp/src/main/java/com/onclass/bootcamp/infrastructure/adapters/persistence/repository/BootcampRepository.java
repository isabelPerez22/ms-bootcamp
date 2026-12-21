package com.onclass.bootcamp.infrastructure.adapters.persistence.repository;

import com.onclass.bootcamp.infrastructure.adapters.persistence.entity.BootcampEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface BootcampRepository extends R2dbcRepository<BootcampEntity, Long> {
}
