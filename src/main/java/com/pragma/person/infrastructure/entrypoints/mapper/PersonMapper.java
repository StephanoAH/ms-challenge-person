package com.pragma.person.infrastructure.entrypoints.mapper;

import com.pragma.person.domain.model.EnrollmentResult;
import com.pragma.person.domain.model.Person;
import com.pragma.person.infrastructure.entrypoints.dto.EnrollmentResponseDTO;
import com.pragma.person.infrastructure.entrypoints.dto.PersonDTO;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PersonMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "role", constant = "USER")
    Person toDomain(PersonDTO dto);

    PersonDTO toDTO(Person person);

    EnrollmentResponseDTO toEnrollmentDTO(EnrollmentResult result);
}
