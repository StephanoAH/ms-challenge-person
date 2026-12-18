package com.pragma.person.domain.api;

import com.pragma.person.domain.model.BootcampSchedule;
import com.pragma.person.domain.model.EnrollmentResult;
import com.pragma.person.domain.model.Person;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface PersonServicePort {
    Mono<Person> registerPerson(Person person, String messageId);
    Flux<Person> getAllPersons();
    Mono<Person> getPersonByName(String name);
    Mono<EnrollmentResult> enrollInBootcamps(Long personId, List<Long> bootcampIds, String messageId);
    Flux<BootcampSchedule> getEnrolledBootcamps(Long personId, String messageId);
    Flux<Person> getPersonsByBootcampId(Long bootcampId);
}
