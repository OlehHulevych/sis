package cz.cvut.fel.ear.sis.rest.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record CreateCourseRequest(@NotBlank String code, @NotBlank String name, String description,
                                  DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

    @Schema(hidden = true)
    @AssertTrue(message = Schedule.MESSAGE)
    public boolean isScheduleValid() {
        return Schedule.isValid(dayOfWeek, startTime, endTime);
    }
}
