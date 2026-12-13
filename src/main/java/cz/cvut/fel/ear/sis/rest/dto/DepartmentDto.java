package cz.cvut.fel.ear.sis.rest.dto;

import cz.cvut.fel.ear.sis.model.Department;

public record DepartmentDto(Long id, String name) {

    public static DepartmentDto from(Department department) {
        return new DepartmentDto(department.getId(), department.getName());
    }
}
