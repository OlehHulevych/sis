package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Student;
import org.springframework.stereotype.Repository;

@Repository
public class StudentDao extends BaseDao<Student> {

    public StudentDao() {
        super(Student.class);
    }

    /** Gives a new student a number derived from the database id, so it is unique without a second sequence. */
    @Override
    public void persist(Student student) {
        super.persist(student);
        if (student.getStudentNumber() == null) {
            student.setStudentNumber("S%06d".formatted(student.getId()));
        }
    }
}
