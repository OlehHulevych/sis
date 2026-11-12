package cz.cvut.fel.ear.sis.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "course_id"}))
@NamedQueries({
        @NamedQuery(name = "Enrollment.findByStudent",
                query = "SELECT e FROM Enrollment e JOIN FETCH e.course WHERE e.student.id = :studentId"),
        @NamedQuery(name = "Enrollment.countByCourse",
                query = "SELECT COUNT(e) FROM Enrollment e WHERE e.course.id = :courseId"),
        @NamedQuery(name = "Enrollment.findByStudentAndCourse",
                query = "SELECT e FROM Enrollment e WHERE e.student.id = :studentId AND e.course.id = :courseId")
})
public class Enrollment {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "student_id")
    private Student student;

    @ManyToOne(optional = false)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(nullable = false)
    private LocalDateTime enrolledAt;

    protected Enrollment() {
    }

    public Enrollment(Student student, Course course) {
        this.student = student;
        this.course = course;
        this.enrolledAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Student getStudent() {
        return student;
    }

    public Course getCourse() {
        return course;
    }

    public LocalDateTime getEnrolledAt() {
        return enrolledAt;
    }
}
