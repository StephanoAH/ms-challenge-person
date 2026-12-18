package com.pragma.person;

import com.pragma.person.domain.api.PersonServicePort;
import com.pragma.person.domain.model.BootcampSchedule;
import com.pragma.person.domain.spi.BootcampGatewayPort;
import com.pragma.person.domain.spi.PersonPersistencePort;
import com.pragma.person.domain.spi.ReportGatewayPort;
import com.pragma.person.domain.usecase.PersonUseCase;
import com.pragma.person.infrastructure.adapters.persistenceadapter.PersonPersistenceAdapter;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.BootcampPersonEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.PersonEntity;
import com.pragma.person.infrastructure.adapters.persistenceadapter.mapper.PersonEntityMapper;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.BootcampPersonRepository;
import com.pragma.person.infrastructure.adapters.persistenceadapter.repository.PersonRepository;
import com.pragma.person.infrastructure.entrypoints.RouterRest;
import com.pragma.person.infrastructure.entrypoints.dto.EnrollmentRequestDTO;
import com.pragma.person.infrastructure.entrypoints.dto.PersonDTO;
import com.pragma.person.infrastructure.entrypoints.handler.PersonHandlerImpl;
import com.pragma.person.infrastructure.entrypoints.mapper.PersonMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonEndToEndTest {

    @Mock
    private PersonRepository personRepository;

    @Mock
    private BootcampPersonRepository bootcampPersonRepository;

    @Mock
    private BootcampGatewayPort bootcampGatewayPort;

    @Mock
    private ReportGatewayPort reportGatewayPort;

    private WebTestClient webTestClient;

    @BeforeEach
    void setUp() {
        PersonEntityMapper entityMapper = Mappers.getMapper(PersonEntityMapper.class);
        PersonMapper entryMapper = Mappers.getMapper(PersonMapper.class);

        PersonPersistencePort persistencePort = new PersonPersistenceAdapter(
                personRepository, bootcampPersonRepository, entityMapper);
        PersonServicePort servicePort = new PersonUseCase(persistencePort, bootcampGatewayPort, reportGatewayPort);
        PersonHandlerImpl handler = new PersonHandlerImpl(servicePort, entryMapper);
        RouterFunction<ServerResponse> router = new RouterRest().routerFunction(handler);

        webTestClient = WebTestClient.bindToRouterFunction(router).build();
    }

    @Test
    @DisplayName("Registra persona válida y responde 201 en español")
    void shouldRegisterPerson() {
        when(personRepository.findByNameOrEmail("Ana Gomez", "ana@onclass.edu")).thenReturn(Mono.empty());
        when(personRepository.save(any(PersonEntity.class))).thenAnswer(inv -> {
            PersonEntity e = inv.getArgument(0);
            return Mono.just(new PersonEntity(1L, e.getName(), e.getEmail(), e.getDescription()));
        });

        webTestClient.post()
                .uri(RouterRest.PERSONS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new PersonDTO(null, "Ana Gomez", "ana@onclass.edu", "Backend dev"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.code").isEqualTo("201")
                .jsonPath("$.message").isEqualTo("Persona registrada exitosamente")
                .jsonPath("$.data.id").isEqualTo(1);
    }

    @Test
    @DisplayName("HU 7 - Inscribe persona en bootcamps con fechas que no se traslapan (201 en español)")
    void shouldEnrollInNonOverlappingBootcamps() {
        when(personRepository.findById(1L))
                .thenReturn(Mono.just(new PersonEntity(1L, "Ana", "ana@onclass.edu", "Dev")));
        when(bootcampPersonRepository.findByIdPerson(1L)).thenReturn(Flux.empty());
        when(bootcampGatewayPort.getBootcampsByIds(eq(List.of(10L, 20L)), any()))
                .thenReturn(Flux.just(
                        new BootcampSchedule(10L, "Bootcamp A", LocalDate.of(2026, 6, 1), 30),
                        new BootcampSchedule(20L, "Bootcamp B", LocalDate.of(2026, 7, 1), 30)
                ));
        when(bootcampPersonRepository.saveAll(anyIterable()))
                .thenReturn(Flux.just(
                        new BootcampPersonEntity(1L, 1L, 10L),
                        new BootcampPersonEntity(2L, 1L, 20L)
                ));
        lenient().when(reportGatewayPort.notifyEnrollmentAsync(any(), any(), any())).thenReturn(Mono.empty());

        webTestClient.post()
                .uri("/api/v1/persons/1/enrollments")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new EnrollmentRequestDTO(List.of(10L, 20L)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.code").isEqualTo("201")
                .jsonPath("$.message").isEqualTo("Inscripción en bootcamps realizada exitosamente")
                .jsonPath("$.data.enrolledBootcampIds.length()").isEqualTo(2);
    }

    @Test
    @DisplayName("HU 7 - Rechaza inscripción cuando dos bootcamps se traslapan en fecha y duración (400 en español)")
    void shouldRejectOverlappingBootcamps() {
        when(personRepository.findById(1L))
                .thenReturn(Mono.just(new PersonEntity(1L, "Ana", "ana@onclass.edu", "Dev")));
        when(bootcampPersonRepository.findByIdPerson(1L))
                .thenReturn(Flux.just(new BootcampPersonEntity(1L, 1L, 10L)));
        when(bootcampGatewayPort.getBootcampsByIds(eq(List.of(10L, 20L)), any()))
                .thenReturn(Flux.just(
                        new BootcampSchedule(10L, "Bootcamp A", LocalDate.of(2026, 6, 1), 30),
                        new BootcampSchedule(20L, "Bootcamp B", LocalDate.of(2026, 6, 15), 30)
                ));

        webTestClient.post()
                .uri("/api/v1/persons/1/enrollments")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new EnrollmentRequestDTO(List.of(20L)))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("400")
                .jsonPath("$.message").isEqualTo("No es posible inscribirse en bootcamps que coincidan en fecha y duración");
    }

    @Test
    @DisplayName("HU 7 - Rechaza inscripción si supera el máximo de 5 bootcamps al tiempo (400 en español)")
    void shouldRejectMoreThan5Bootcamps() {
        when(personRepository.findById(1L))
                .thenReturn(Mono.just(new PersonEntity(1L, "Ana", "ana@onclass.edu", "Dev")));
        when(bootcampPersonRepository.findByIdPerson(1L))
                .thenReturn(Flux.just(
                        new BootcampPersonEntity(1L, 1L, 1L),
                        new BootcampPersonEntity(2L, 1L, 2L),
                        new BootcampPersonEntity(3L, 1L, 3L),
                        new BootcampPersonEntity(4L, 1L, 4L),
                        new BootcampPersonEntity(5L, 1L, 5L)
                ));

        webTestClient.post()
                .uri("/api/v1/persons/1/enrollments")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new EnrollmentRequestDTO(List.of(6L)))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.code").isEqualTo("400")
                .jsonPath("$.message").isEqualTo("Una persona puede inscribirse en máximo 5 bootcamps al tiempo");
    }
}
