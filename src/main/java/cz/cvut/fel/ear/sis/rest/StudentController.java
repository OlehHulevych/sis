package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.rest.dto.CreateStudentRequest;
import cz.cvut.fel.ear.sis.rest.dto.StudentDto;
import cz.cvut.fel.ear.sis.rest.dto.UpdateStudentRequest;
import cz.cvut.fel.ear.sis.service.UserService;
import jakarta.validation.Valid;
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

/** The service allows only the admin to manage students. */
@RestController
@RequestMapping("/students")
public class StudentController {

    private final UserService userService;

    public StudentController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public List<StudentDto> list() {
        return userService.findAllStudents().stream()
                .sorted(Comparator.comparing(Student::getLastName).thenComparing(Student::getFirstName))
                .map(StudentDto::from)
                .toList();
    }

    @GetMapping("/{id}")
    public StudentDto get(@PathVariable Long id) {
        return StudentDto.from(userService.findStudent(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentDto create(@Valid @RequestBody CreateStudentRequest request) {
        Student created = (Student) userService.createStudent(request.username(), request.password(),
                request.firstName(), request.lastName(), request.email(), request.studentNumber());
        return StudentDto.from(created);
    }

    /** Username and password cannot be changed here. */
    @PutMapping("/{id}")
    public StudentDto update(@PathVariable Long id, @Valid @RequestBody UpdateStudentRequest request) {
        return StudentDto.from(userService.updateStudent(id, request.firstName(), request.lastName(),
                request.email(), request.studentNumber()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        userService.findStudent(id); // 404 if the id belongs to a different kind of user
        userService.delete(id);
    }
}
