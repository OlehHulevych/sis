package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.*;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.stereotype.Repository;

import java.time.DayOfWeek;
import java.util.ArrayList;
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

    public long countByBuilding(Long buildingId) {
        return em.createNamedQuery("Course.countByBuilding", Long.class)
                .setParameter("buildingId", buildingId)
                .getSingleResult();
    }

    public List<Course> search(String name, String code, Long teacherId, Boolean hasFreeCapacity,
                               String sortBy, boolean ascending, int offset, int limit) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Course> cq = cb.createQuery(Course.class);
        Root<Course> course = cq.from(Course.class);

        List<Predicate> predicates = new ArrayList<>();

        if (name != null && !name.isBlank()) {
            predicates.add(cb.like(cb.lower(course.get(Course_.name)), "%" + name.toLowerCase() + "%"));
        }

        if (code != null && !code.isBlank()) {
            predicates.add(cb.like(cb.lower(course.get(Course_.code)), "%" + code.toLowerCase() + "%"));
        }
        if (teacherId != null) {
            Join<Course, Teacher> teachers = course.join(Course_.teachers);
            predicates.add(cb.equal(teachers.get(Teacher_.id), teacherId));
            cq.distinct(true);
        }
        if (Boolean.TRUE.equals(hasFreeCapacity)) {
            Join<Course, Room> room = course.join(Course_.room);
            Subquery<Long> enrollmentCount = cq.subquery(Long.class);
            Root<Enrollment> enrollment = enrollmentCount.from(Enrollment.class);
            enrollmentCount.select(cb.count(enrollment))
                    .where(cb.equal(enrollment.get(Enrollment_.course), course));

            predicates.add(cb.lessThan(enrollmentCount, room.get(Room_.capacity).as(Long.class)));
        }

        cq.where(predicates.toArray(new Predicate[0]));

        Path<?> sortPath = "code".equalsIgnoreCase(sortBy) ? course.get(Course_.code) : course.get(Course_.name);
        cq.orderBy(ascending ? cb.asc(sortPath) : cb.desc(sortPath));

        TypedQuery<Course> query = em.createQuery(cq);
        if (offset > 0) {
            query.setFirstResult(offset);
        }
        if (limit > 0) {
            query.setMaxResults(limit);
        }
        return query.getResultList();
    }
}
