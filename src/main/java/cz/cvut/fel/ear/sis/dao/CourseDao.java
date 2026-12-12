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
        // Lock after loading: a lock mode passed to find() would also apply to the joined, unversioned Room.
        Course course = em.find(Course.class, id);
        if (course != null) {
            em.lock(course, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
        }
        return course;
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

    public List<Course> findByRoom(Long roomId) {
        return em.createNamedQuery("Course.findByRoom", Course.class)
                .setParameter("roomId", roomId)
                .getResultList();
    }

    public long countByRoom(Long roomId) {
        return em.createNamedQuery("Course.countByRoom", Long.class)
                .setParameter("roomId", roomId)
                .getSingleResult();
    }
}
