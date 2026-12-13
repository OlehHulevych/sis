package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record UpdateTeacherRequest(@NotBlank String firstName, @NotBlank String lastName,
                                   @Email String email, @NotNull Long departmentId, String office) {
}
