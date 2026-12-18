package com.pragma.person.infrastructure.entrypoints.handler;

import com.pragma.person.domain.api.PersonServicePort;
import com.pragma.person.domain.enums.TechnicalMessage;
import com.pragma.person.domain.exceptions.BusinessException;
import com.pragma.person.domain.exceptions.TechnicalException;
import com.pragma.person.infrastructure.entrypoints.dto.EnrollmentRequestDTO;
import com.pragma.person.infrastructure.entrypoints.dto.PersonDTO;
import com.pragma.person.infrastructure.entrypoints.mapper.PersonMapper;
import com.pragma.person.infrastructure.entrypoints.util.APIResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;
import reactor.util.context.Context;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class PersonHandlerImpl {

    public static final String X_MESSAGE_ID = "X-Message-Id";

    private final PersonServicePort servicePort;
    private final PersonMapper mapper;

    public Mono<ServerResponse> registerPerson(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return request.bodyToMono(PersonDTO.class)
                .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                .flatMap(dto -> servicePort.registerPerson(mapper.toDomain(dto), messageId))
                .map(mapper::toDTO)
                .flatMap(saved -> buildSuccess(HttpStatus.CREATED, messageId, TechnicalMessage.PERSON_CREATED, saved))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getAllPersons(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return servicePort.getAllPersons()
                .map(mapper::toDTO)
                .collectList()
                .flatMap(list -> buildSuccess(HttpStatus.OK, messageId, TechnicalMessage.PERSONS_FOUND, list))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getPersonRoleByName(ServerRequest request) {
        String messageId = resolveMessageId(request);
        String name = request.queryParam("name").orElse("");
        return servicePort.getPersonByName(name)
                .map(mapper::toDTO)
                .flatMap(person -> buildSuccess(HttpStatus.OK, messageId, TechnicalMessage.PERSONS_FOUND, person))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getEnrolledBootcamps(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "personId")
                .flatMapMany(personId -> servicePort.getEnrolledBootcamps(personId, messageId))
                .collectList()
                .flatMap(bootcamps -> buildSuccess(HttpStatus.OK, messageId, TechnicalMessage.PERSONS_FOUND, bootcamps))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> enrollInBootcamps(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "personId")
                .flatMap(personId -> request.bodyToMono(EnrollmentRequestDTO.class)
                        .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.INVALID_REQUEST)))
                        .flatMap(dto -> servicePort.enrollInBootcamps(personId, dto.getBootcampIds(), messageId)))
                .map(mapper::toEnrollmentDTO)
                .flatMap(res -> buildSuccess(HttpStatus.CREATED, messageId, TechnicalMessage.ENROLLMENT_CREATED, res))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    public Mono<ServerResponse> getPersonsByBootcampId(ServerRequest request) {
        String messageId = resolveMessageId(request);
        return parsePathLong(request, "bootcampId")
                .flatMapMany(servicePort::getPersonsByBootcampId)
                .map(mapper::toDTO)
                .collectList()
                .flatMap(list -> buildSuccess(HttpStatus.OK, messageId, TechnicalMessage.PERSONS_FOUND, list))
                .contextWrite(Context.of(X_MESSAGE_ID, messageId))
                .transform(mono -> handleErrors(mono, messageId));
    }

    private Mono<Long> parsePathLong(ServerRequest request, String name) {
        try {
            return Mono.just(Long.parseLong(request.pathVariable(name)));
        } catch (NumberFormatException ex) {
            return Mono.error(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));
        }
    }

    private Mono<ServerResponse> handleErrors(Mono<ServerResponse> mono, String messageId) {
        return mono
                .doOnError(ex -> log.error("Error procesando solicitud de personas messageId={}", messageId, ex))
                .onErrorResume(ServerWebInputException.class, ex -> buildError(HttpStatus.BAD_REQUEST, messageId, TechnicalMessage.INVALID_REQUEST))
                .onErrorResume(BusinessException.class, ex -> {
                    HttpStatus status = switch (ex.getTechnicalMessage()) {
                        case PERSON_ALREADY_EXISTS, ALREADY_ENROLLED -> HttpStatus.CONFLICT;
                        case PERSON_NOT_FOUND, BOOTCAMP_NOT_FOUND -> HttpStatus.NOT_FOUND;
                        default -> HttpStatus.BAD_REQUEST;
                    };
                    return buildError(status, messageId, ex.getTechnicalMessage());
                })
                .onErrorResume(TechnicalException.class, ex -> buildError(HttpStatus.INTERNAL_SERVER_ERROR, messageId, TechnicalMessage.INTERNAL_ERROR))
                .onErrorResume(ex -> buildError(HttpStatus.INTERNAL_SERVER_ERROR, messageId, TechnicalMessage.INTERNAL_ERROR));
    }

    private <T> Mono<ServerResponse> buildSuccess(HttpStatus status, String identifier, TechnicalMessage msg, T data) {
        return ServerResponse.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(APIResponse.<T>builder()
                        .code(msg.getCode())
                        .message(msg.getMessage())
                        .identifier(identifier)
                        .date(Instant.now().toString())
                        .data(data)
                        .build());
    }

    private Mono<ServerResponse> buildError(HttpStatus status, String identifier, TechnicalMessage msg) {
        return ServerResponse.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(APIResponse.<Void>builder()
                        .code(msg.getCode())
                        .message(msg.getMessage())
                        .identifier(identifier)
                        .date(Instant.now().toString())
                        .errors(List.of(APIResponse.ErrorDTO.builder()
                                .code(msg.getCode())
                                .param(msg.getParam())
                                .message(msg.getMessage())
                                .build()))
                        .build());
    }

    private String resolveMessageId(ServerRequest request) {
        String header = request.headers().firstHeader(X_MESSAGE_ID);
        return (header != null && !header.isBlank()) ? header : UUID.randomUUID().toString();
    }
}
