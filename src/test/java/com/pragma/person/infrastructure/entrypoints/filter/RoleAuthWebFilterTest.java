package com.pragma.person.infrastructure.entrypoints.filter;

import com.pragma.person.domain.model.Person;
import com.pragma.person.domain.spi.PersonPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleAuthWebFilterTest {

    @Mock
    private PersonPersistencePort personPersistencePort;

    @Mock
    private WebFilterChain filterChain;

    private RoleAuthWebFilter filter;

    @BeforeEach
    void setUp() {
        filter = new RoleAuthWebFilter(personPersistencePort);
        lenient().when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("Permite el registro público de persona sin header X-User-Name")
    void allowsPublicPersonRegistrationWithoutHeader() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/api/v1/persons").build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        verify(filterChain).filter(exchange);
    }

    @Test
    @DisplayName("Retorna 401 Unauthorized cuando falta el header X-User-Name")
    void returns401WhenHeaderIsMissing() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/persons").build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }

    @Test
    @DisplayName("Permite al usuario consultar sus propias inscripciones")
    void allowsUserToViewOwnEnrollments() {
        Person user = new Person(5L, "alice", "alice@test.com", "dev", "USER");
        when(personPersistencePort.findByName("alice")).thenReturn(Mono.just(user));

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/persons/5/enrollments")
                        .header(RoleAuthWebFilter.X_USER_NAME, "alice")
                        .build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        verify(filterChain).filter(exchange);
    }

    @Test
    @DisplayName("Retorna 403 Forbidden cuando un usuario intenta consultar inscripciones de otra persona")
    void returns403WhenUserTriesToViewAnotherPersonsEnrollments() {
        Person user = new Person(5L, "alice", "alice@test.com", "dev", "USER");
        when(personPersistencePort.findByName("alice")).thenReturn(Mono.just(user));

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/persons/99/enrollments")
                        .header(RoleAuthWebFilter.X_USER_NAME, "alice")
                        .build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }

    @Test
    @DisplayName("Retorna 403 Forbidden cuando un usuario intenta listar todas las personas")
    void returns403WhenUserTriesToListAllPersons() {
        Person user = new Person(5L, "alice", "alice@test.com", "dev", "USER");
        when(personPersistencePort.findByName("alice")).thenReturn(Mono.just(user));

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/persons")
                        .header(RoleAuthWebFilter.X_USER_NAME, "alice")
                        .build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }

    @Test
    @DisplayName("Permite al administrador acceder a cualquier endpoint")
    void allowsAdminToAccessAnyEndpoint() {
        Person admin = new Person(1L, "admin", "admin@pragma.com", "Admin", "ADMIN");
        when(personPersistencePort.findByName("admin")).thenReturn(Mono.just(admin));

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/v1/persons/99/enrollments")
                        .header(RoleAuthWebFilter.X_USER_NAME, "admin")
                        .build());

        StepVerifier.create(filter.filter(exchange, filterChain))
                .verifyComplete();

        verify(filterChain).filter(exchange);
    }
}
