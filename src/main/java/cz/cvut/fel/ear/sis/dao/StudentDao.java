package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Student;
import org.springframework.stereotype.Repository;

@Repository
public class StudentDao extends BaseDao<Student> {

    public StudentDao() {
        super(Student.class);
    }
}
