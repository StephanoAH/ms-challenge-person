package com.pragma.person.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos de la persona. Al registrarse públicamente se asigna rol USER automáticamente.")
public class PersonDTO {

    @Schema(description = "Identificador generado automáticamente (solo lectura)", accessMode = Schema.AccessMode.READ_ONLY)
    private Long id;

    @Schema(description = "Nombre único de la persona (se usa en el header X-User-Name)", example = "juan.perez", requiredMode = Schema.RequiredMode.REQUIRED)
    private String name;

    @Schema(description = "Correo electrónico único", example = "juan.perez@pragma.com", requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @Schema(description = "Descripción o perfil de la persona", example = "Desarrollador backend interesado en WebFlux")
    private String description;

    @Schema(description = "Rol asignado (solo lectura / gestionado por ADMIN; en registro público siempre es USER)", accessMode = Schema.AccessMode.READ_ONLY, example = "USER")
    private String role;
}
