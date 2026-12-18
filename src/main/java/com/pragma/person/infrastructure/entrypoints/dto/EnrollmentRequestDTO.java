package com.pragma.person.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lista de IDs de bootcamps a los cuales inscribir a la persona")
public class EnrollmentRequestDTO {

    @Schema(description = "IDs de bootcamps (máximo 5 simultáneos y sin cruce de fechas)", example = "[1, 2]", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Long> bootcampIds;
}
