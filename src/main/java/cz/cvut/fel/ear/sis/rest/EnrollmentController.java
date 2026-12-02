package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.rest.dto.CourseDto;
import cz.cvut.fel.ear.sis.rest.dto.EnrollmentDto;
import cz.cvut.fel.ear.sis.security.UserDetailsImpl;
import cz.cvut.fel.ear.sis.service.EnrollmentService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The student is always taken from the logged-in user, never from the request,
 * so a student can only act for themselves.
 */
@RestController
public class EnrollmentController {

    private final EnrollmentService enrollmentService;

    public EnrollmentController(EnrollmentService enrollmentService) {
        this.enrollmentService = enrollmentService;
    }

    @PostMapping("/courses/{courseId}/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public EnrollmentDto enroll(@PathVariable Long courseId, @AuthenticationPrincipal UserDetailsImpl me) {
        return EnrollmentDto.from(enrollmentService.enroll(me.getId(), courseId));
    }

    @DeleteMapping("/courses/{courseId}/enrollments")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long courseId, @AuthenticationPrincipal UserDetailsImpl me) {
        enrollmentService.cancel(me.getId(), courseId);
    }

    @GetMapping("/me/courses")
    public List<CourseDto> myCourses(@AuthenticationPrincipal UserDetailsImpl me) {
        return enrollmentService.findCoursesOfStudent(me.getId()).stream()
                .map(CourseDto::from)
                .toList();
    }
}
