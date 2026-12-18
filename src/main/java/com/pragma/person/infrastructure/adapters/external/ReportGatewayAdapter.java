package com.pragma.person.infrastructure.adapters.external;

import com.pragma.person.domain.model.Person;
import com.pragma.person.domain.spi.ReportGatewayPort;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

@RequiredArgsConstructor
@Slf4j
public class ReportGatewayAdapter implements ReportGatewayPort {

    private static final String X_MESSAGE_ID = "X-Message-Id";
    private final WebClient reportWebClient;

    @Override
    public Mono<Void> notifyEnrollmentAsync(Long bootcampId, Person person, String messageId) {
        Map<String, Object> body = Map.of(
                "id", person.id(),
                "name", person.name(),
                "email", person.email()
        );
        return reportWebClient.patch()
                .uri("/api/v1/reports/bootcamps/{bootcampId}/enrollments", bootcampId)
                .header(X_MESSAGE_ID, messageId != null ? messageId : "")
                .header("X-Internal-Call", "true")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .retrieve()
                .toBodilessEntity()
                .then()
                .doOnError(ex -> log.warn("Fallo asíncrono notificando inscripción en reporte bootcampId={}: {}",
                        bootcampId, ex.getMessage()))
                .onErrorResume(ex -> Mono.empty());
    }
}
