package com.pragma.person.infrastructure.adapters.persistenceadapter;

import com.pragma.person.domain.enums.TechnicalMessage;
import com.pragma.person.domain.exceptions.BusinessException;
import com.pragma.person.domain.exceptions.TechnicalException;
import com.pragma.person.domain.model.Person;
import com.pragma.person.domain.spi.PersonPersistencePort;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.BootcampPersonEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.mapper.PersonEntityMapper;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.BootcampPersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RequiredArgsConstructor
public class PersonPersistenceAdapter implements PersonPersistencePort {

    private final PersonRepository personRepository;
    private final BootcampPersonRepository bootcampPersonRepository;
    private final PersonEntityMapper mapper;

    @Override
    public Mono<Person> save(Person person) {
        return personRepository.save(mapper.toEntity(person))
                .map(mapper::toModel)
                .onErrorMap(DataIntegrityViolationException.class, ex -> new BusinessException(TechnicalMessage.PERSON_ALREADY_EXISTS))
                .onErrorMap(ex -> !(ex instanceof BusinessException),
                        ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Boolean> existsByNameOrEmail(String name, String email) {
        return personRepository.findByNameOrEmail(name, email)
                .map(e -> true)
                .defaultIfEmpty(false)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Person> findById(Long id) {
        return personRepository.findById(id)
                .map(mapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Long> findEnrolledBootcampIdsByPersonId(Long personId) {
        return bootcampPersonRepository.findByIdPerson(personId)
                .map(BootcampPersonEntity::getIdBootcamp)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Void> saveEnrollments(Long personId, List<Long> bootcampIds) {
        List<BootcampPersonEntity> entities = bootcampIds.stream()
                .map(bId -> new BootcampPersonEntity(null, personId, bId))
                .toList();
        return bootcampPersonRepository.saveAll(entities)
                .then()
                .onErrorMap(DataIntegrityViolationException.class, ex -> new BusinessException(TechnicalMessage.ALREADY_ENROLLED))
                .onErrorMap(ex -> !(ex instanceof BusinessException),
                        ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Person> findPersonsByBootcampId(Long bootcampId) {
        return bootcampPersonRepository.findByIdBootcamp(bootcampId)
                .map(BootcampPersonEntity::getIdPerson)
                .collectList()
                .flatMapMany(ids -> ids.isEmpty() ? Flux.empty() : personRepository.findByIdIn(ids))
                .map(mapper::toModel)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }
}
