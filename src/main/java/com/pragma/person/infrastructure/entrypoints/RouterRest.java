package com.pragma.person.infrastructure.entrypoints;

import com.pragma.person.infrastructure.entrypoints.dto.EnrollmentRequestDTO;
import com.pragma.person.infrastructure.entrypoints.dto.PersonDTO;
import com.pragma.person.infrastructure.entrypoints.handler.PersonHandlerImpl;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RouterRest {

    public static final String PERSONS_PATH = "/api/v1/persons";
    public static final String PERSON_ROLE_PATH = "/api/v1/persons/role";
    public static final String ENROLLMENTS_PATH = "/api/v1/persons/{personId}/enrollments";
    public static final String BOOTCAMP_PERSONS_PATH = "/api/v1/persons/bootcamps/{bootcampId}";

    @Bean
    @RouterOperations({
            @RouterOperation(
                    path = PERSONS_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    consumes = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.POST,
                    beanClass = PersonHandlerImpl.class,
                    beanMethod = "registerPerson",
                    operation = @Operation(
                            operationId = "registerPerson",
                            summary = "Registrar una nueva persona",
                            tags = {"Personas"},
                            requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = PersonDTO.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Persona registrada exitosamente")
                            }
                    )
            ),
            @RouterOperation(
                    path = ENROLLMENTS_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    consumes = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.POST,
                    beanClass = PersonHandlerImpl.class,
                    beanMethod = "enrollInBootcamps",
                    operation = @Operation(
                            operationId = "enrollInBootcamps",
                            summary = "Inscribir una persona en uno o más bootcamps (HU 7)",
                            description = "Valida máximo 5 bootcamps simultáneos y que no coincidan en fecha de lanzamiento y duración.",
                            tags = {"Inscripciones"},
                            requestBody = @RequestBody(required = true, content = @Content(schema = @Schema(implementation = EnrollmentRequestDTO.class))),
                            responses = {
                                    @ApiResponse(responseCode = "201", description = "Inscripción realizada exitosamente"),
                                    @ApiResponse(responseCode = "400", description = "Cruce de fechas o límite de 5 bootcamps excedido")
                            }
                    )
            ),
            @RouterOperation(
                    path = PERSONS_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.GET,
                    beanClass = PersonHandlerImpl.class,
                    beanMethod = "getAllPersons",
                    operation = @Operation(
                            operationId = "getAllPersons",
                            summary = "Listar todas las personas registradas (solo ADMIN)",
                            tags = {"Personas"},
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Personas consultadas exitosamente")
                            }
                    )
            ),
            @RouterOperation(
                    path = ENROLLMENTS_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.GET,
                    beanClass = PersonHandlerImpl.class,
                    beanMethod = "getEnrolledBootcamps",
                    operation = @Operation(
                            operationId = "getEnrolledBootcamps",
                            summary = "Consultar bootcamps en los que está inscrita una persona",
                            tags = {"Inscripciones"},
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Bootcamps inscritos consultados exitosamente"),
                                    @ApiResponse(responseCode = "403", description = "No autorizado para consultar inscripciones de otra persona"),
                                    @ApiResponse(responseCode = "404", description = "Persona no encontrada")
                            }
                    )
            ),
            @RouterOperation(
                    path = BOOTCAMP_PERSONS_PATH,
                    produces = {MediaType.APPLICATION_JSON_VALUE},
                    method = RequestMethod.GET,
                    beanClass = PersonHandlerImpl.class,
                    beanMethod = "getPersonsByBootcampId",
                    operation = @Operation(
                            operationId = "getPersonsByBootcampId",
                            summary = "Listar personas inscritas a un bootcamp",
                            tags = {"Inscripciones"},
                            responses = {
                                    @ApiResponse(responseCode = "200", description = "Personas consultadas exitosamente")
                            }
                    )
            )
    })
    public RouterFunction<ServerResponse> routerFunction(PersonHandlerImpl handler) {
        return route(POST(PERSONS_PATH), handler::registerPerson)
                .andRoute(GET(PERSONS_PATH), handler::getAllPersons)
                .andRoute(GET(PERSON_ROLE_PATH), handler::getPersonRoleByName)
                .andRoute(POST(ENROLLMENTS_PATH), handler::enrollInBootcamps)
                .andRoute(GET(ENROLLMENTS_PATH), handler::getEnrolledBootcamps)
                .andRoute(GET(BOOTCAMP_PERSONS_PATH), handler::getPersonsByBootcampId);
    }
}
