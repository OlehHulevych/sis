package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Enrollment;
import jakarta.persistence.NoResultException;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class EnrollmentDao extends BaseDao<Enrollment> {

    public EnrollmentDao() {
        super(Enrollment.class);
    }

    public List<Enrollment> findByStudent(Long studentId) {
        return em.createNamedQuery("Enrollment.findByStudent", Enrollment.class)
                .setParameter("studentId", studentId)
                .getResultList();
    }

    public long countByCourse(Long courseId) {
        return em.createNamedQuery("Enrollment.countByCourse", Long.class)
                .setParameter("courseId", courseId)
                .getSingleResult();
    }

    public Enrollment findByStudentAndCourse(Long studentId, Long courseId) {
        try {
            return em.createNamedQuery("Enrollment.findByStudentAndCourse", Enrollment.class)
                    .setParameter("studentId", studentId)
                    .setParameter("courseId", courseId)
                    .getSingleResult();
        } catch (NoResultException e) {
            return null;
        }
    }
}
