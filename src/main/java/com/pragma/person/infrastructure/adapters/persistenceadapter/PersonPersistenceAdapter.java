package com.pragma.person.infrastructure.adapters.persistenceadapter;

import com.pragma.person.domain.enums.TechnicalMessage;
import com.pragma.person.domain.exceptions.BusinessException;
import com.pragma.person.domain.exceptions.TechnicalException;
import com.pragma.person.domain.model.Person;
import com.pragma.person.domain.spi.PersonPersistencePort;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.BootcampPersonEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.PersonEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.RoleEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.mapper.PersonEntityMapper;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.BootcampPersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.PersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@RequiredArgsConstructor
public class PersonPersistenceAdapter implements PersonPersistencePort {

    private static final String DEFAULT_ROLE_NAME = "USER";

    private final PersonRepository personRepository;
    private final BootcampPersonRepository bootcampPersonRepository;
    private final RoleRepository roleRepository;
    private final PersonEntityMapper mapper;

    @Override
    public Mono<Person> save(Person person) {
        String targetRoleName = (person.role() == null || person.role().isBlank()) ? DEFAULT_ROLE_NAME : person.role();
        return roleRepository.findByName(targetRoleName)
                .switchIfEmpty(Mono.error(new TechnicalException(
                        new IllegalStateException("Role not found: " + targetRoleName),
                        TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS)))
                .flatMap(roleEntity -> {
                    PersonEntity entity = mapper.toEntity(person);
                    entity.setIdRole(roleEntity.getId());
                    return personRepository.save(entity)
                            .map(saved -> toModelWithRole(saved, roleEntity.getName()));
                })
                .onErrorMap(DataIntegrityViolationException.class, ex -> new BusinessException(TechnicalMessage.PERSON_ALREADY_EXISTS))
                .onErrorMap(ex -> !(ex instanceof BusinessException) && !(ex instanceof TechnicalException),
                        ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Boolean> existsByNameOrEmail(String name, String email) {
        return personRepository.findByNameOrEmail(name, email)
                .map(entity -> true)
                .defaultIfEmpty(false)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Person> findById(Long id) {
        return personRepository.findById(id)
                .flatMap(this::resolveRoleAndMap)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Mono<Person> findByName(String name) {
        return personRepository.findByName(name)
                .flatMap(this::resolveRoleAndMap)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Override
    public Flux<Person> findAll() {
        return roleRepository.findAll()
                .collectMap(RoleEntity::getId, RoleEntity::getName)
                .flatMapMany(roleNamesById -> personRepository.findAll()
                        .map(entity -> toModelWithRole(entity, roleNamesById.getOrDefault(entity.getIdRole(), DEFAULT_ROLE_NAME))))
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
                .map(bootcampId -> new BootcampPersonEntity(null, personId, bootcampId))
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
                .flatMap(this::resolveRoleAndMap)
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    private Mono<Person> resolveRoleAndMap(PersonEntity entity) {
        if (entity.getIdRole() == null) {
            return Mono.just(toModelWithRole(entity, DEFAULT_ROLE_NAME));
        }
        return roleRepository.findById(entity.getIdRole())
                .map(roleEntity -> toModelWithRole(entity, roleEntity.getName()))
                .defaultIfEmpty(toModelWithRole(entity, DEFAULT_ROLE_NAME));
    }

    private Person toModelWithRole(PersonEntity entity, String roleName) {
        return new Person(entity.getId(), entity.getName(), entity.getEmail(), entity.getDescription(), roleName);
    }
}
