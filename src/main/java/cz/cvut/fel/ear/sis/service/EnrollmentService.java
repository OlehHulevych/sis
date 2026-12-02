package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.EnrollmentDao;
import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.exception.EnrollmentException;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Enrollment;
import cz.cvut.fel.ear.sis.model.Student;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class EnrollmentService {

    private final CourseDao courseDao;
    private final StudentDao studentDao;
    private final EnrollmentDao enrollmentDao;

    public EnrollmentService(CourseDao courseDao, StudentDao studentDao, EnrollmentDao enrollmentDao) {
        this.courseDao = courseDao;
        this.studentDao = studentDao;
        this.enrollmentDao = enrollmentDao;
    }

    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    @Transactional
    public Enrollment enroll(Long studentId, Long courseId) {
        Student student = studentDao.find(studentId);
        if (student == null) {
            throw new NotFoundException("Student", studentId);
        }
        Course course = courseDao.findForEnrollment(courseId);
        if (course == null) {
            throw new NotFoundException("Course", courseId);
        }
        if (course.getRoom() == null) {
            throw new EnrollmentException("Course " + course.getCode() + " has no room allocated");
        }
        if (enrollmentDao.findByStudentAndCourse(studentId, courseId) != null) {
            throw new EnrollmentException("Student is already enrolled in course " + course.getCode());
        }
        if (enrollmentDao.countByCourse(courseId) >= course.getRoom().getCapacity()) {
            throw new EnrollmentException("Course " + course.getCode() + " is full");
        }
        Enrollment enrollment = new Enrollment(student, course);
        course.getEnrollments().add(enrollment);
        enrollmentDao.persist(enrollment);
        return enrollment;
    }


    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    @Transactional
    public void cancel(Long studentId, Long courseId) {
        Enrollment enrollment = enrollmentDao.findByStudentAndCourse(studentId, courseId);
        if (enrollment == null) {
            throw new EnrollmentException("Student is not enrolled in this course");
        }
        enrollment.getCourse().getEnrollments().remove(enrollment);
    }
    @PreAuthorize("hasRole('STUDENT') and #studentId == principal.id")
    @Transactional(readOnly = true)
    public List<Course> findCoursesOfStudent(Long studentId) {
        return enrollmentDao.findByStudent(studentId).stream().map(Enrollment::getCourse).toList();
    }
}
