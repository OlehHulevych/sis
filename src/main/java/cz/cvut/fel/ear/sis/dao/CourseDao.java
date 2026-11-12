package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Course;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.List;

@Repository
public class CourseDao extends BaseDao<Course> {

    public CourseDao() {
        super(Course.class);
    }

    /** Finds a course and increments its version, so concurrent enrollments are serialized. */
    public Course findForEnrollment(Long id) {
        return em.find(Course.class, id, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
    }

    public List<Course> findByTeacher(Long teacherId) {
        return em.createNamedQuery("Course.findByTeacher", Course.class)
                .setParameter("teacherId", teacherId)
                .getResultList();
    }

    public List<Course> findByRoomAndDay(Long roomId, DayOfWeek day) {
        return em.createNamedQuery("Course.findByRoomAndDay", Course.class)
                .setParameter("roomId", roomId)
                .setParameter("day", day)
                .getResultList();
    }
}
