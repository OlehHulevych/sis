package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.EnrollmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.exception.EnrollmentException;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.model.Teacher;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import static cz.cvut.fel.ear.sis.TestAuth.loginAs;
import static cz.cvut.fel.ear.sis.TestAuth.logout;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class EnrollmentServiceTest {

    @Autowired
    private EnrollmentService enrollmentService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private StudentDao studentDao;
    @Autowired
    private TeacherDao teacherDao;
    @Autowired
    private EnrollmentDao enrollmentDao;
    @Autowired
    private EntityManager em;

    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private DepartmentDao departmentDao;

    private Building building;
    private Teacher teacher;
    private Course course;

    @BeforeEach
    void setUp() {
        Department department = new Department("KSI");
        departmentDao.persist(department);
        building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        teacher = new Teacher("teacher", "pw", "Jan", "Novak", department);
        teacherDao.persist(teacher);
        loginAs(teacher);
        course = courseService.create(teacher.getId(), "EAR", "Enterprise Applications");
    }

    @AfterEach
    void tearDown() {
        logout();
    }

    private Student newStudent(String username) {
        Student student = new Student(username, "pw", "Eva", "Svobodova", "SN-" + username);
        studentDao.persist(student);
        return student;
    }

    /** Allocates a new room to the course as the course's teacher; the caller must log in again afterwards. */
    private void allocateRoomWithCapacity(String name, int capacity) {
        Room room = new Room(name, building, capacity);
        roomDao.persist(room);
        loginAs(teacher);
        courseService.allocateRoom(course.getId(), room.getId());
    }

    @Test
    void enrollSucceedsWhenCapacityIsFree() {
        Student student = newStudent("s1");
        allocateRoomWithCapacity("T9:105", 2);
        loginAs(student);

        enrollmentService.enroll(student.getId(), course.getId());

        assertEquals(1, enrollmentDao.countByCourse(course.getId()));
        assertEquals(1, enrollmentService.findCoursesOfStudent(student.getId()).size());
    }

    @Test
    void enrollFailsWhenCourseIsFull() {
        Student first = newStudent("s1");
        Student second = newStudent("s2");
        allocateRoomWithCapacity("T9:105", 1);
        loginAs(first);
        enrollmentService.enroll(first.getId(), course.getId());
        loginAs(second);

        assertThrows(EnrollmentException.class, () -> enrollmentService.enroll(second.getId(), course.getId()));
    }

    @Test
    void enrollFailsWithoutRoom() {
        Student student = newStudent("s1");
        loginAs(student);

        assertThrows(EnrollmentException.class, () -> enrollmentService.enroll(student.getId(), course.getId()));
    }

    @Test
    void enrollFailsWhenAlreadyEnrolled() {
        Student student = newStudent("s1");
        allocateRoomWithCapacity("T9:105", 5);
        loginAs(student);
        enrollmentService.enroll(student.getId(), course.getId());

        assertThrows(EnrollmentException.class, () -> enrollmentService.enroll(student.getId(), course.getId()));
    }

    @Test
    void cancelFreesTheSeat() {
        Student first = newStudent("s1");
        Student second = newStudent("s2");
        allocateRoomWithCapacity("T9:105", 1);
        loginAs(first);
        enrollmentService.enroll(first.getId(), course.getId());

        enrollmentService.cancel(first.getId(), course.getId());
        em.flush();

        assertEquals(0, enrollmentDao.countByCourse(course.getId()));
        loginAs(second);
        assertDoesNotThrow(() -> enrollmentService.enroll(second.getId(), course.getId()));
    }

    @Test
    void removingCourseCascadesToEnrollments() {
        Student student = newStudent("s1");
        allocateRoomWithCapacity("T9:105", 5);
        loginAs(student);
        enrollmentService.enroll(student.getId(), course.getId());
        em.flush();

        courseDao.remove(course);
        em.flush();

        assertEquals(0, enrollmentDao.findByStudent(student.getId()).size());
    }

    @Test
    void studentCannotEnrollAnotherStudent() {
        Student me = newStudent("s1");
        Student someoneElse = newStudent("s2");
        allocateRoomWithCapacity("T9:105", 5);
        loginAs(me);

        assertThrows(AccessDeniedException.class,
                () -> enrollmentService.enroll(someoneElse.getId(), course.getId()));
    }

    @Test
    void studentCannotCancelEnrollmentOfAnotherStudent() {
        Student me = newStudent("s1");
        Student someoneElse = newStudent("s2");
        allocateRoomWithCapacity("T9:105", 5);
        loginAs(someoneElse);
        enrollmentService.enroll(someoneElse.getId(), course.getId());
        loginAs(me);

        assertThrows(AccessDeniedException.class,
                () -> enrollmentService.cancel(someoneElse.getId(), course.getId()));
    }

    @Test
    void studentCannotListCoursesOfAnotherStudent() {
        Student me = newStudent("s1");
        Student someoneElse = newStudent("s2");
        loginAs(me);

        assertThrows(AccessDeniedException.class,
                () -> enrollmentService.findCoursesOfStudent(someoneElse.getId()));
    }

    @Test
    void teacherCannotEnroll() {
        Student student = newStudent("s1");
        allocateRoomWithCapacity("T9:105", 5);
        loginAs(teacher);

        assertThrows(AccessDeniedException.class,
                () -> enrollmentService.enroll(student.getId(), course.getId()));
    }
}
