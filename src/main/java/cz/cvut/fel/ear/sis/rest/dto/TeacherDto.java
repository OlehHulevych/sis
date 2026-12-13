package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Teacher;

/** Never contains the password. */
public record TeacherDto(Long id, String username, String firstName, String lastName, String email,
                         Long departmentId, String departmentName, String office) {

    public static TeacherDto from(Teacher teacher) {
        Department department = teacher.getDepartment();
        return new TeacherDto(teacher.getId(), teacher.getUsername(), teacher.getFirstName(),
                teacher.getLastName(), teacher.getEmail(),
                department == null ? null : department.getId(),
                department == null ? null : department.getName(),
                teacher.getOffice());
    }
}
