package com.pragma.person.infrastructure.adapters.persistenceadapter.mapper;

import com.pragma.person.domain.model.Person;
import com.pragma.person.infrastructure.adapters.persistenceadapter.entity.PersonEntity;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PersonEntityMapper {
    Person toModel(PersonEntity entity);
    PersonEntity toEntity(Person person);
}
