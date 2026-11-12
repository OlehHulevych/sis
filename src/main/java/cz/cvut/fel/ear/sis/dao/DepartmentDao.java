package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.Department;
import org.springframework.stereotype.Repository;

@Repository
public class DepartmentDao extends BaseDao<Department> {

    public DepartmentDao() {
        super(Department.class);
    }
}
