package com.pragma.person.domain.spi;

import com.pragma.person.domain.model.Person;
import reactor.core.publisher.Mono;

public interface ReportGatewayPort {
    Mono<Void> notifyEnrollmentAsync(Long bootcampId, Person person, String messageId);
}
