package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.rest.dto.AllocateRoomRequest;
import cz.cvut.fel.ear.sis.rest.dto.CourseDto;
import cz.cvut.fel.ear.sis.rest.dto.CreateCourseRequest;
import cz.cvut.fel.ear.sis.rest.dto.UpdateCourseRequest;
import cz.cvut.fel.ear.sis.security.UserDetailsImpl;
import cz.cvut.fel.ear.sis.service.CourseService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Courses")
@RestController
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** The logged-in teacher becomes a teacher of the new course. */
    @Operation(summary = "Create a course; the logged-in teacher teaches it")
    @PostMapping("/courses")
    @ResponseStatus(HttpStatus.CREATED)
    public CourseDto create(@Valid @RequestBody CreateCourseRequest request,
                            @AuthenticationPrincipal UserDetailsImpl me) {
        return CourseDto.from(courseService.create(me.getId(), request.code(), request.name(),
                request.description(), request.dayOfWeek(), request.startTime(), request.endTime()));
    }

    /**
     * All filters are optional. {@code hasFreeCapacity=true} returns only courses that have a room with a free place.
     * {@code sortBy} is "name" (default) or "code"; a {@code limit} of 0 means no limit.
     */
    @Operation(summary = "Search courses")
    @GetMapping("/courses")
    public List<CourseDto> list(@RequestParam(required = false) String name,
                                @RequestParam(required = false) String code,
                                @RequestParam(required = false) Long teacherId,
                                @RequestParam(required = false) Boolean hasFreeCapacity,
                                @RequestParam(defaultValue = "name") String sortBy,
                                @RequestParam(defaultValue = "true") boolean ascending,
                                @RequestParam(defaultValue = "0") int offset,
                                @RequestParam(defaultValue = "0") int limit) {
        return courseService.search(name, code, teacherId, hasFreeCapacity, sortBy, ascending, offset, limit)
                .stream().map(CourseDto::from).toList();
    }

    @Operation(summary = "Get a course")
    @GetMapping("/courses/{id}")
    public CourseDto get(@PathVariable Long id) {
        return CourseDto.from(courseService.find(id));
    }

    @Operation(summary = "Update a course (its teacher or admin)")
    @PutMapping("/courses/{id}")
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest request) {
        return CourseDto.from(courseService.update(id, request.code(), request.name(), request.description(),
                request.dayOfWeek(), request.startTime(), request.endTime()));
    }

    /** Also removes the enrollments of the course. */
    @Operation(summary = "Delete a course and its enrollments (its teacher or admin)")
    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        courseService.delete(id);
    }

    @Operation(summary = "Add a teacher to a course (its teacher or admin)")
    @PutMapping("/courses/{id}/teachers/{teacherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addTeacher(@PathVariable Long id, @PathVariable Long teacherId) {
        courseService.addTeacher(id, teacherId);
    }

    @Operation(summary = "Remove a teacher, except the last one (its teacher or admin)")
    @DeleteMapping("/courses/{id}/teachers/{teacherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeTeacher(@PathVariable Long id, @PathVariable Long teacherId) {
        courseService.removeTeacher(id, teacherId);
    }

    @Operation(summary = "Allocate a room (its teacher or admin)")
    @PutMapping("/courses/{id}/room")
    public CourseDto allocateRoom(@PathVariable Long id, @Valid @RequestBody AllocateRoomRequest request) {
        courseService.allocateRoom(id, request.roomId());
        return CourseDto.from(courseService.find(id));
    }

    @Operation(summary = "List the courses of a teacher")
    @GetMapping("/teachers/{teacherId}/courses")
    public List<CourseDto> coursesOfTeacher(@PathVariable Long teacherId) {
        return courseService.findByTeacher(teacherId).stream().map(CourseDto::from).toList();
    }
}
