package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Department;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@PreAuthorize("hasRole('ADMIN')")
public class DepartmentService {
    private final DepartmentDao departmentDao;

    public DepartmentService(DepartmentDao departmentDao) {
        this.departmentDao = departmentDao;
    }

    @Transactional
    public Department create(String name) {
        Department department = new Department(name);
        departmentDao.persist(department);
        return department;
    }

    @Transactional(readOnly = true)
    public Department find(Long id) {
        Department department = departmentDao.find(id);
        if (department == null) {
            throw new NotFoundException("Department", id);
        }
        return department;
    }

    @Transactional(readOnly = true)
    public List<Department> findAll() {
        return departmentDao.findAll();
    }

    @Transactional
    public Department update(Long id, String name) {
        Department department = find(id);
        department.setName(name);
        return departmentDao.update(department);
    }

    @Transactional
    public void delete(Long id) {
        Department department = find(id);
        if (!department.getTeachers().isEmpty()) {
            throw new SisException("Department " + department.getName() + " still has teachers");
        }
        departmentDao.remove(department);
    }
}
