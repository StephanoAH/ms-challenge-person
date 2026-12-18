package com.pragma.person.infrastructure.adapters.persistenceadapter.repository;

import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.PersonEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;

public interface PersonRepository extends ReactiveCrudRepository<PersonEntity, Long> {
    Mono<PersonEntity> findByNameOrEmail(String name, String email);
    Mono<PersonEntity> findByName(String name);
    Flux<PersonEntity> findByIdIn(Collection<Long> ids);
}
