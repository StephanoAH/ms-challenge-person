package com.pragma.person.domain.spi;

import com.pragma.person.domain.model.Person;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PersonPersistencePort {
    Mono<Person> save(Person person);
    Mono<Boolean> existsByNameOrEmail(String name, String email);
    Mono<Person> findById(Long id);
    Mono<Person> findByName(String name);
    Flux<Person> findAll();
    Flux<Long> findEnrolledBootcampIdsByPersonId(Long personId);
    Mono<Void> saveEnrollments(Long personId, List<Long> bootcampIds);
    Flux<Person> findPersonsByBootcampId(Long bootcampId);
}
