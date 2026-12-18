package com.pragma.person.infrastructure.adapters.persistenceadapter.repository;

import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.RoleEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Mono;

public interface RoleRepository extends ReactiveCrudRepository<RoleEntity, Long> {
    Mono<RoleEntity> findByName(String name);
}
