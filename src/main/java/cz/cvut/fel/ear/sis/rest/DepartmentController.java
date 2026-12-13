package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.rest.dto.DepartmentDto;
import cz.cvut.fel.ear.sis.rest.dto.DepartmentRequest;
import cz.cvut.fel.ear.sis.service.DepartmentService;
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

/** The service allows only the admin to use departments. */
@Tag(name = "Departments (admin)")
@RestController
@RequestMapping("/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @Operation(summary = "List departments")
    @GetMapping
    public List<DepartmentDto> list() {
        return departmentService.findAll().stream()
                .sorted(Comparator.comparing(Department::getName))
                .map(DepartmentDto::from)
                .toList();
    }

    @Operation(summary = "Get a department")
    @GetMapping("/{id}")
    public DepartmentDto get(@PathVariable Long id) {
        return DepartmentDto.from(departmentService.find(id));
    }

    @Operation(summary = "Create a department")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DepartmentDto create(@Valid @RequestBody DepartmentRequest request) {
        return DepartmentDto.from(departmentService.create(request.name()));
    }

    @Operation(summary = "Update a department")
    @PutMapping("/{id}")
    public DepartmentDto update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request) {
        return DepartmentDto.from(departmentService.update(id, request.name()));
    }

    @Operation(summary = "Delete a department")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        departmentService.delete(id);
    }
}
