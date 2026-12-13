package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.model.Teacher;
import cz.cvut.fel.ear.sis.rest.dto.CreateTeacherRequest;
import cz.cvut.fel.ear.sis.rest.dto.TeacherDto;
import cz.cvut.fel.ear.sis.rest.dto.UpdateTeacherRequest;
import cz.cvut.fel.ear.sis.service.UserService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;

/** The service allows only the admin to manage teachers. */
@Tag(name = "Teachers (admin)")
@RestController
@RequestMapping("/teachers")
public class TeacherController {

    private final UserService userService;

    public TeacherController(UserService userService) {
        this.userService = userService;
    }

    @Operation(summary = "List teachers")
    @GetMapping
    public List<TeacherDto> list() {
        return userService.findAllTeachers().stream()
                .sorted(Comparator.comparing(Teacher::getLastName).thenComparing(Teacher::getFirstName))
                .map(TeacherDto::from)
                .toList();
    }

    @Operation(summary = "Get a teacher")
    @GetMapping("/{id}")
    public TeacherDto get(@PathVariable Long id) {
        return TeacherDto.from(userService.findTeacher(id));
    }

    @Operation(summary = "Create a teacher")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherDto create(@Valid @RequestBody CreateTeacherRequest request) {
        Teacher created = userService.createTeacher(request.username(), request.password(),
                request.firstName(), request.lastName(), request.email(), request.departmentId(), request.office());
        return TeacherDto.from(created);
    }

    /** Username and password cannot be changed here. */
    @Operation(summary = "Update a teacher")
    @PutMapping("/{id}")
    public TeacherDto update(@PathVariable Long id, @Valid @RequestBody UpdateTeacherRequest request) {
        return TeacherDto.from(userService.updateTeacher(id, request.firstName(), request.lastName(),
                request.email(), request.departmentId(), request.office()));
    }

    @Operation(summary = "Delete a teacher")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        userService.findTeacher(id); // 404 if the id belongs to a different kind of user
        userService.delete(id);
    }
}
