package com.pragma.person.infrastructure.adapters.persistenceadapter.repository;

import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.BootcampPersonEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

public interface BootcampPersonRepository extends ReactiveCrudRepository<BootcampPersonEntity, Long> {
    Flux<BootcampPersonEntity> findByIdPerson(Long idPerson);
    Flux<BootcampPersonEntity> findByIdBootcamp(Long idBootcamp);
}
