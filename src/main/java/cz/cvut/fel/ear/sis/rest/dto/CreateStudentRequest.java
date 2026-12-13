package cz.cvut.fel.ear.sis.rest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateStudentRequest(@NotBlank String username, @NotBlank @Size(max = 72) String password,
                                   @NotBlank String firstName, @NotBlank String lastName,
                                   @Email String email, @NotBlank String studentNumber) {
}
