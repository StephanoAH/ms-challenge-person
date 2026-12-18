package com.pragma.person.infrastructure.adapters.external;

import com.pragma.person.domain.enums.TechnicalMessage;
import com.pragma.person.domain.exceptions.TechnicalException;
import com.pragma.person.domain.model.BootcampSchedule;
import com.pragma.person.domain.spi.BootcampGatewayPort;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class BootcampGatewayAdapter implements BootcampGatewayPort {

    private static final String X_MESSAGE_ID = "X-Message-Id";
    private static final ParameterizedTypeReference<ExtResponse<List<ExtBootcampDTO>>> LIST_TYPE =
            new ParameterizedTypeReference<>() {};

    private final WebClient bootcampWebClient;

    @Override
    public Flux<BootcampSchedule> getBootcampsByIds(List<Long> bootcampIds, String messageId) {
        if (bootcampIds == null || bootcampIds.isEmpty()) {
            return Flux.empty();
        }
        String ids = bootcampIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return bootcampWebClient.get()
                .uri(uriBuilder -> uriBuilder.path("/api/v1/bootcamps").queryParam("ids", ids).build())
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .retrieve()
                .bodyToMono(LIST_TYPE)
                .flatMapMany(resp -> Flux.fromIterable(resp != null && resp.getData() != null
                        ? resp.getData() : Collections.emptyList()))
                .map(dto -> new BootcampSchedule(dto.getId(), dto.getName(), dto.getLaunchDate(), dto.getDuration()))
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR_IN_ADAPTERS));
    }

    @Data
    private static class ExtResponse<T> {
        private T data;
    }

    @Data
    private static class ExtBootcampDTO {
        private Long id;
        private String name;
        private LocalDate launchDate;
        private Integer duration;
    }
}
