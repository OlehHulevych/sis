package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Student;

/** Never contains the password. */
public record StudentDto(Long id, String username, String firstName, String lastName, String email,
                         String studentNumber) {

    public static StudentDto from(Student student) {
        return new StudentDto(student.getId(), student.getUsername(), student.getFirstName(),
                student.getLastName(), student.getEmail(), student.getStudentNumber());
    }
}
