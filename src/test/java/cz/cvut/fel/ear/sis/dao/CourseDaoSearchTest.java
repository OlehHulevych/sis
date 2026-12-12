package cz.cvut.fel.ear.sis.dao;

import cz.cvut.fel.ear.sis.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CourseDaoSearchTest {

    @Autowired
    private CourseDao courseDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private TeacherDao teacherDao;
    @Autowired
    private StudentDao studentDao;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private EnrollmentDao enrollmentDao;

    private Teacher novak;
    private Teacher dvorak;

    @BeforeEach
    void setUp() {
        Department dep = new Department("KSI");
        departmentDao.persist(dep);
        novak = new Teacher("novak", "pw", "Jan", "Novak", dep);
        dvorak = new Teacher("dvorak", "pw", "Petr", "Dvorak", dep);
        teacherDao.persist(novak);
        teacherDao.persist(dvorak);

        Building b = new Building("T9", "Thakurova 9");
        buildingDao.persist(b);
        Room fullRoom = new Room("T9:101", b, 1);
        Room freeRoom = new Room("T9:102", b, 5);
        roomDao.persist(fullRoom);
        roomDao.persist(freeRoom);

        Course ear = new Course("B6B36EAR", "Enterprise Architectures", novak);
        ear.setRoom(fullRoom);
        courseDao.persist(ear);

        Course omo = new Course("B6B36OMO", "Object Modeling", dvorak);
        omo.setRoom(freeRoom);
        courseDao.persist(omo);

        Course wa2 = new Course("B6B36WA2", "Web Applications", novak);
        courseDao.persist(wa2);

        Student s1 = new Student("eva", "pw", "Eva", "Novakova", "SN-1");
        studentDao.persist(s1);
        Enrollment e = new Enrollment(s1, ear);
        ear.getEnrollments().add(e);
        enrollmentDao.persist(e);
    }

    @Test
    void filtersByNameAndCodeCaseInsensitive() {
        List<Course> byName = courseDao.search("enterprise", null, null, null, "name", true, 0, 10);
        assertEquals(1, byName.size());
        assertEquals("B6B36EAR", byName.get(0).getCode());

        List<Course> byCode = courseDao.search(null, "omo", null, null, "code", true, 0, 10);
        assertEquals(1, byCode.size());
        assertEquals("B6B36OMO", byCode.get(0).getCode());
    }

    @Test
    void filtersByTeacher() {
        List<Course> res = courseDao.search(null, null, novak.getId(), null, "code", true, 0, 10);
        assertEquals(2, res.size());
        assertEquals("B6B36EAR", res.get(0).getCode());
        assertEquals("B6B36WA2", res.get(1).getCode());
    }

    @Test
    void filtersByFreeCapacity() {
        List<Course> res = courseDao.search(null, null, null, true, "code", true, 0, 10);
        assertEquals(1, res.size());
        assertEquals("B6B36OMO", res.get(0).getCode());
    }

    @Test
    void supportsSortingAndPagination() {
        List<Course> desc = courseDao.search(null, null, null, null, "code", false, 0, 10);
        assertEquals("B6B36WA2", desc.get(0).getCode());

        List<Course> page = courseDao.search(null, null, null, null, "code", true, 1, 1);
        assertEquals(1, page.size());
        assertEquals("B6B36OMO", page.get(0).getCode());
    }
}
