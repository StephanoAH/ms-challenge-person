package com.pragma.person.domain.model;

public record Person(Long id, String name, String email, String description, String role) {
    public Person(Long id, String name, String email, String description) {
        this(id, name, email, description, "USER");
    }
}
