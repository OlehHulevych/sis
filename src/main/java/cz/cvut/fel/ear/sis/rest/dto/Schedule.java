package cz.cvut.fel.ear.sis.rest.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** A course is either unscheduled or has a day, a start and a later end. Anything else would skip the room clash check. */
final class Schedule {

    static final String MESSAGE = "needs day, start and end together (or none of them), with start before end";

    private Schedule() {
    }

    static boolean isValid(DayOfWeek day, LocalTime start, LocalTime end) {
        if (day == null && start == null && end == null) {
            return true;
        }
        return day != null && start != null && end != null && start.isBefore(end);
    }
}
