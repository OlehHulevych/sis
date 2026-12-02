package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record CreateCourseRequest(@NotBlank String code, @NotBlank String name, String description,
                                  DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {
}
