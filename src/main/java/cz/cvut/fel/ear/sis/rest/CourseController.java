package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.rest.dto.AllocateRoomRequest;
import cz.cvut.fel.ear.sis.rest.dto.CourseDto;
import cz.cvut.fel.ear.sis.rest.dto.CreateCourseRequest;
import cz.cvut.fel.ear.sis.rest.dto.UpdateCourseRequest;
import cz.cvut.fel.ear.sis.security.UserDetailsImpl;
import cz.cvut.fel.ear.sis.service.CourseService;
import jakarta.validation.Valid;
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

@RestController
public class CourseController {

    private final CourseService courseService;

    public CourseController(CourseService courseService) {
        this.courseService = courseService;
    }

    /** The logged-in teacher becomes a teacher of the new course. */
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

    @GetMapping("/courses/{id}")
    public CourseDto get(@PathVariable Long id) {
        return CourseDto.from(courseService.find(id));
    }

    @PutMapping("/courses/{id}")
    public CourseDto update(@PathVariable Long id, @Valid @RequestBody UpdateCourseRequest request) {
        return CourseDto.from(courseService.update(id, request.code(), request.name(), request.description(),
                request.dayOfWeek(), request.startTime(), request.endTime()));
    }

    /** Also removes the enrollments of the course. */
    @DeleteMapping("/courses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        courseService.delete(id);
    }

    @PutMapping("/courses/{id}/teachers/{teacherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addTeacher(@PathVariable Long id, @PathVariable Long teacherId) {
        courseService.addTeacher(id, teacherId);
    }

    @DeleteMapping("/courses/{id}/teachers/{teacherId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeTeacher(@PathVariable Long id, @PathVariable Long teacherId) {
        courseService.removeTeacher(id, teacherId);
    }

    @PutMapping("/courses/{id}/room")
    public CourseDto allocateRoom(@PathVariable Long id, @Valid @RequestBody AllocateRoomRequest request) {
        courseService.allocateRoom(id, request.roomId());
        return CourseDto.from(courseService.find(id));
    }

    @GetMapping("/teachers/{teacherId}/courses")
    public List<CourseDto> coursesOfTeacher(@PathVariable Long teacherId) {
        return courseService.findByTeacher(teacherId).stream().map(CourseDto::from).toList();
    }
}
