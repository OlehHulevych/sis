package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.NotBlank;

/** Body of both creating and updating a department. */
public record DepartmentRequest(@NotBlank String name) {
}
