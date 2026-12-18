package com.pragma.person.domain.model;

import java.time.LocalDate;

public record BootcampSchedule(Long id, String name, LocalDate launchDate, Integer duration) {
    public LocalDate endDate() {
        return launchDate.plusDays(duration);
    }

    public boolean overlapsWith(BootcampSchedule other) {
        return this.launchDate.isBefore(other.endDate()) && other.launchDate.isBefore(this.endDate());
    }
}
