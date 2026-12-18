package com.pragma.person.domain.spi;

import com.pragma.person.domain.model.BootcampSchedule;
import reactor.core.publisher.Flux;

import java.util.List;

public interface BootcampGatewayPort {
    Flux<BootcampSchedule> getBootcampsByIds(List<Long> bootcampIds, String messageId);
}
