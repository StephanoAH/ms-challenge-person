package com.pragma.person.infrastructure.entrypoints.filter;

import com.pragma.person.domain.spi.PersonPersistencePort;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class RoleAuthWebFilter implements WebFilter {

    public static final String X_USER_NAME = "X-User-Name";
    public static final String X_INTERNAL_CALL = "X-Internal-Call";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_USER = "USER";
    private static final Pattern ENROLLMENTS_PATTERN = Pattern.compile("^/api/v1/persons/(\\d+)/enrollments$");

    private final PersonPersistencePort personPersistencePort;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String path = exchange.getRequest().getURI().getPath();
        HttpMethod method = exchange.getRequest().getMethod();

        if (isPublicPath(path, method) || isInternalCall(exchange)) {
            return chain.filter(exchange);
        }

        String userName = exchange.getRequest().getHeaders().getFirst(X_USER_NAME);
        if (userName == null || userName.isBlank()) {
            return writeError(exchange, HttpStatus.UNAUTHORIZED, "Header X-User-Name es obligatorio");
        }

        return personPersistencePort.findByName(userName.trim())
                .switchIfEmpty(Mono.defer(() -> writeError(exchange, HttpStatus.UNAUTHORIZED, "Usuario no encontrado: " + userName)
                        .then(Mono.empty())))
                .flatMap(person -> {
                    if (ROLE_ADMIN.equalsIgnoreCase(person.role())) {
                        return chain.filter(exchange);
                    }
                    if (ROLE_USER.equalsIgnoreCase(person.role()) && isAllowedForUser(path, method, person.id())) {
                        return chain.filter(exchange);
                    }
                    return writeError(exchange, HttpStatus.FORBIDDEN, "No tiene permisos para acceder a este recurso");
                });
    }

    private boolean isPublicPath(String path, HttpMethod method) {
        if (path.startsWith("/swagger-ui") || path.startsWith("/v3/api-docs")
                || path.startsWith("/webjars") || path.startsWith("/actuator")) {
            return true;
        }
        if (HttpMethod.POST.equals(method) && "/api/v1/persons".equals(path)) {
            return true;
        }
        return HttpMethod.GET.equals(method) && "/api/v1/persons/role".equals(path);
    }

    private boolean isInternalCall(ServerWebExchange exchange) {
        String internalHeader = exchange.getRequest().getHeaders().getFirst(X_INTERNAL_CALL);
        return "true".equalsIgnoreCase(internalHeader);
    }

    private boolean isAllowedForUser(String path, HttpMethod method, Long authenticatedPersonId) {
        if (!HttpMethod.POST.equals(method) && !HttpMethod.GET.equals(method)) {
            return false;
        }
        Matcher matcher = ENROLLMENTS_PATTERN.matcher(path);
        if (!matcher.matches()) {
            return false;
        }
        Long requestedPersonId = Long.parseLong(matcher.group(1));
        return requestedPersonId.equals(authenticatedPersonId);
    }

    private Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String message) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = String.format("{\"code\":\"%d\",\"message\":\"%s\"}", status.value(), message);
        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8));
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
