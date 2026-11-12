package cz.cvut.fel.ear.sis.model;

import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;

import java.util.HashSet;
import java.util.Set;

@Entity
public class Teacher extends User {

    @ManyToOne
    private Department department;

    private String office;

    @ManyToMany(mappedBy = "teachers")
    private Set<Course> courses = new HashSet<>();

    protected Teacher() {
    }

    public Teacher(String username, String password, String firstName, String lastName, Department department) {
        super(username, password, firstName, lastName, Role.TEACHER);
        this.department = department;
    }

    public Department getDepartment() {
        return department;
    }

    public void setDepartment(Department department) {
        this.department = department;
    }

    public String getOffice() {
        return office;
    }

    public void setOffice(String office) {
        this.office = office;
    }

    public Set<Course> getCourses() {
        return courses;
    }
}
