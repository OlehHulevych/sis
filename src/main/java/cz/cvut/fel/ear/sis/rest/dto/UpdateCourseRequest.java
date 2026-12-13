package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record UpdateCourseRequest(@NotBlank String code, @NotBlank String name, String description,
                                  DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

    @AssertTrue(message = Schedule.MESSAGE)
    public boolean isScheduleValid() {
        return Schedule.isValid(dayOfWeek, startTime, endTime);
    }
}
