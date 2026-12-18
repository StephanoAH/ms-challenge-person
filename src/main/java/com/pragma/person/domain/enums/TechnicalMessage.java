package com.pragma.person.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500", "Ocurrió un error interno, por favor intente nuevamente", ""),
    INTERNAL_ERROR_IN_ADAPTERS("500", "Ocurrió un error al comunicarse con la base de datos o un servicio externo", ""),
    INVALID_REQUEST("400", "Solicitud inválida, por favor verifique los datos enviados", ""),
    INVALID_PARAMETERS("400", "Parámetros inválidos, por favor verifique los datos enviados", ""),
    PERSON_CREATED("201", "Persona registrada exitosamente", ""),
    ENROLLMENT_CREATED("201", "Inscripción en bootcamps realizada exitosamente", ""),
    PERSONS_FOUND("200", "Personas consultadas exitosamente", ""),
    PERSON_ALREADY_EXISTS("409", "El nombre o correo de la persona ya se encuentra registrado", "email"),
    PERSON_NOT_FOUND("404", "La persona solicitada no existe", "personId"),
    PERSON_NAME_REQUIRED("400", "El nombre de la persona es obligatorio", "name"),
    PERSON_EMAIL_INVALID("400", "El correo electrónico es obligatorio y debe tener un formato válido", "email"),
    BOOTCAMP_IDS_REQUIRED("400", "Debe seleccionar al menos un bootcamp para inscribirse", "bootcampIds"),
    DUPLICATE_BOOTCAMP_IDS("400", "No se permiten bootcamps repetidos en la inscripción", "bootcampIds"),
    ALREADY_ENROLLED("409", "La persona ya se encuentra inscrita en uno o más de los bootcamps seleccionados", "bootcampIds"),
    MAX_BOOTCAMPS_EXCEEDED("400", "Una persona puede inscribirse en máximo 5 bootcamps al tiempo", "bootcampIds"),
    BOOTCAMP_NOT_FOUND("404", "Uno o más bootcamps seleccionados no existen", "bootcampIds"),
    BOOTCAMP_SCHEDULE_OVERLAP("400", "No es posible inscribirse en bootcamps que coincidan en fecha y duración", "bootcampIds");

    private final String code;
    private final String message;
    private final String param;
}
