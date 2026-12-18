package com.pragma.person.domain.usecase;

import com.pragma.person.domain.api.PersonServicePort;
import com.pragma.person.domain.enums.TechnicalMessage;
import com.pragma.person.domain.exceptions.BusinessException;
import com.pragma.person.domain.model.BootcampSchedule;
import com.pragma.person.domain.model.EnrollmentResult;
import com.pragma.person.domain.model.Person;
import com.pragma.person.domain.spi.BootcampGatewayPort;
import com.pragma.person.domain.spi.PersonPersistencePort;
import com.pragma.person.domain.spi.ReportGatewayPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

public class PersonUseCase implements PersonServicePort {

    public static final int MAX_CONCURRENT_BOOTCAMPS = 5;
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private final PersonPersistencePort persistencePort;
    private final BootcampGatewayPort bootcampGatewayPort;
    private final ReportGatewayPort reportGatewayPort;

    public PersonUseCase(PersonPersistencePort persistencePort,
                         BootcampGatewayPort bootcampGatewayPort,
                         ReportGatewayPort reportGatewayPort) {
        this.persistencePort = persistencePort;
        this.bootcampGatewayPort = bootcampGatewayPort;
        this.reportGatewayPort = reportGatewayPort;
    }

    @Override
    public Mono<Person> registerPerson(Person person, String messageId) {
        if (person == null) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST));
        }
        String name = person.name() == null ? null : person.name().trim();
        if (name == null || name.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.PERSON_NAME_REQUIRED));
        }
        String email = person.email() == null ? null : person.email().trim().toLowerCase();
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) {
            return Mono.error(new BusinessException(TechnicalMessage.PERSON_EMAIL_INVALID));
        }
        String desc = person.description() == null ? null : person.description().trim();

        return persistencePort.existsByNameOrEmail(name, email)
                .filter(exists -> !exists)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.PERSON_ALREADY_EXISTS)))
                .flatMap(ok -> persistencePort.save(new Person(null, name, email, desc)));
    }

    @Override
    public Mono<EnrollmentResult> enrollInBootcamps(Long personId, List<Long> bootcampIds, String messageId) {
        if (personId == null || personId <= 0) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));
        }
        if (bootcampIds == null || bootcampIds.isEmpty()) {
            return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_IDS_REQUIRED));
        }
        Set<Long> uniqueRequested = new HashSet<>(bootcampIds);
        if (uniqueRequested.size() != bootcampIds.size() || uniqueRequested.contains(null)) {
            return Mono.error(new BusinessException(TechnicalMessage.DUPLICATE_BOOTCAMP_IDS));
        }

        return persistencePort.findById(personId)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.PERSON_NOT_FOUND)))
                .flatMap(person -> persistencePort.findEnrolledBootcampIdsByPersonId(personId)
                        .collectList()
                        .flatMap(existingIds -> validateAndPersistEnrollment(person, existingIds, bootcampIds, messageId)));
    }

    @Override
    public Flux<Person> getPersonsByBootcampId(Long bootcampId) {
        if (bootcampId == null || bootcampId <= 0) {
            return Flux.error(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));
        }
        return persistencePort.findPersonsByBootcampId(bootcampId);
    }

    private Mono<EnrollmentResult> validateAndPersistEnrollment(Person person, List<Long> existingIds,
                                                                List<Long> requestedIds, String messageId) {
        Set<Long> existingSet = new HashSet<>(existingIds);
        boolean anyAlreadyEnrolled = requestedIds.stream().anyMatch(existingSet::contains);
        if (anyAlreadyEnrolled) {
            return Mono.error(new BusinessException(TechnicalMessage.ALREADY_ENROLLED));
        }

        List<Long> allBootcampIds = new ArrayList<>(existingIds);
        allBootcampIds.addAll(requestedIds);
        if (allBootcampIds.size() > MAX_CONCURRENT_BOOTCAMPS) {
            return Mono.error(new BusinessException(TechnicalMessage.MAX_BOOTCAMPS_EXCEEDED));
        }

        return bootcampGatewayPort.getBootcampsByIds(allBootcampIds, messageId)
                .collectList()
                .flatMap(schedules -> {
                    Set<Long> foundIds = new HashSet<>();
                    for (BootcampSchedule s : schedules) {
                        foundIds.add(s.id());
                    }
                    boolean allRequestedExist = requestedIds.stream().allMatch(foundIds::contains);
                    if (!allRequestedExist) {
                        return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_NOT_FOUND));
                    }

                    if (hasAnyScheduleOverlap(schedules)) {
                        return Mono.error(new BusinessException(TechnicalMessage.BOOTCAMP_SCHEDULE_OVERLAP));
                    }

                    return persistencePort.saveEnrollments(person.id(), requestedIds)
                            .thenReturn(new EnrollmentResult(person.id(), allBootcampIds))
                            .doOnSuccess(res -> Flux.fromIterable(requestedIds)
                                    .flatMap(bId -> reportGatewayPort.notifyEnrollmentAsync(bId, person, messageId))
                                    .subscribeOn(Schedulers.boundedElastic())
                                    .subscribe(v -> {}, ex -> {}));
                });
    }

    private boolean hasAnyScheduleOverlap(List<BootcampSchedule> schedules) {
        for (int i = 0; i < schedules.size(); i++) {
            for (int j = i + 1; j < schedules.size(); j++) {
                if (schedules.get(i).overlapsWith(schedules.get(j))) {
                    return true;
                }
            }
        }
        return false;
    }
}
