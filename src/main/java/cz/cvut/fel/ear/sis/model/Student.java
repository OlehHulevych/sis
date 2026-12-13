package cz.cvut.fel.ear.sis.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
public class Student extends User {

    @Column(unique = true)
    private String studentNumber;

    @OneToMany(mappedBy = "student", cascade = CascadeType.REMOVE)
    @OrderBy("enrolledAt DESC")
    private List<Enrollment> enrollments = new ArrayList<>();

    protected Student() {
    }

    /** The student number is assigned when the student is persisted. */
    public Student(String username, String password, String firstName, String lastName) {
        super(username, password, firstName, lastName, Role.STUDENT);
    }

    public Student(String username, String password, String firstName, String lastName, String studentNumber) {
        super(username, password, firstName, lastName, Role.STUDENT);
        this.studentNumber = studentNumber;
    }

    public String getStudentNumber() {
        return studentNumber;
    }

    public void setStudentNumber(String studentNumber) {
        this.studentNumber = studentNumber;
    }

    public List<Enrollment> getEnrollments() {
        return enrollments;
    }
}
