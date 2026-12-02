package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Enrollment;

import java.time.LocalDateTime;

public record EnrollmentDto(Long id, Long courseId, String courseCode, LocalDateTime enrolledAt) {

    public static EnrollmentDto from(Enrollment enrollment) {
        return new EnrollmentDto(
                enrollment.getId(),
                enrollment.getCourse().getId(),
                enrollment.getCourse().getCode(),
                enrollment.getEnrolledAt());
    }
}
