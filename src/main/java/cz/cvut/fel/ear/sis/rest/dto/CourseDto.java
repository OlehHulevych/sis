package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Course;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record CourseDto(Long id, String code, String name, String description,
                        DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime, Long roomId, String roomName) {

    public static CourseDto from(Course course) {
        return new CourseDto(
                course.getId(),
                course.getCode(),
                course.getName(),
                course.getDescription(),
                course.getDayOfWeek(),
                course.getStartTime(),
                course.getEndTime(),
                course.getRoom() == null ? null : course.getRoom().getId(),
                course.getRoom() == null ? null : course.getRoom().getName());
    }
}
