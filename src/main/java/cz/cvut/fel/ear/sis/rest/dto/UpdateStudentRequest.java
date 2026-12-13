package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateStudentRequest(@NotBlank String firstName, @NotBlank String lastName,
                                   @Email String email, @NotBlank String studentNumber) {
}
