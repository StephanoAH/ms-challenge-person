package com.pragma.person.domain.model;

import java.util.List;

public record EnrollmentResult(Long personId, List<Long> enrolledBootcampIds) {
}
