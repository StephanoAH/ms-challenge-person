package com.pragma.person.infrastructure.adapters.persistenceadapter.mapper;

import com.pragma.person.domain.model.Person;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.PersonEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface PersonEntityMapper {
    @Mapping(target = "role", ignore = true)
    Person toModel(PersonEntity entity);

    @Mapping(target = "idRole", ignore = true)
    PersonEntity toEntity(Person person);
}
