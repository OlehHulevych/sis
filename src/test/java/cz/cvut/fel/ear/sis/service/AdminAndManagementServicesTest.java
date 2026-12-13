package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.exception.NotFoundException;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static cz.cvut.fel.ear.sis.TestAuth.loginAs;
import static cz.cvut.fel.ear.sis.TestAuth.logout;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AdminAndManagementServicesTest {

    @Autowired
    private BuildingService buildingService;
    @Autowired
    private DepartmentService departmentService;
    @Autowired
    private RoomService roomService;
    @Autowired
    private UserService userService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private EnrollmentService enrollmentService;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserDao userDao;

    private User admin;

    @BeforeEach
    void setUp() {
        admin = User.admin("test-admin", "pw", "Test", "Admin");
        userDao.persist(admin);
        loginAs(admin);
    }

    @AfterEach
    void tearDown() {
        logout();
    }

    @Test
    void userServiceHashesPasswordAndRejectsDuplicateUsername() {
        User student = userService.createStudent("eva", "secret123", "Eva", "Svobodova", "eva@cvut.cz", "SN-10");
        assertNotEquals("secret123", student.getPassword());
        assertTrue(passwordEncoder.matches("secret123", student.getPassword()));

        assertThrows(SisException.class, () ->
                userService.createStudent("eva", "other", "Eva2", "Test", "e2@cvut.cz", "SN-11"));
    }

    @Test
    void roomCannotBeDeletedWhenCoursesAreAssigned() {
        Building b = buildingService.create("T9", "Thakurova 9");
        Room r = roomService.create("T9:105", b.getId(), 20);
        Department dep = departmentService.create("KSI");
        Teacher t = userService.createTeacher("novak", "pw", "Jan", "Novak", "n@cvut.cz", dep.getId(), "A-101");

        loginAs(t);
        Course c = courseService.create(t.getId(), "EAR", "Enterprise");
        courseService.allocateRoom(c.getId(), r.getId());

        loginAs(admin);
        assertThrows(SisException.class, () -> roomService.delete(r.getId()));
        assertThrows(SisException.class, () -> buildingService.delete(b.getId()));
    }

    @Test
    void roomCapacityCannotDropBelowCurrentEnrollments() {
        Building b = buildingService.create("T9", "Thakurova 9");
        Room r = roomService.create("T9:105", b.getId(), 2);
        Department dep = departmentService.create("KSI");
        Teacher t = userService.createTeacher("novak", "pw", "Jan", "Novak", "n@cvut.cz", dep.getId(), "A-101");
        User s1 = userService.createStudent("s1", "pw", "A", "B", "1@cvut.cz", "SN-1");
        User s2 = userService.createStudent("s2", "pw", "C", "D", "2@cvut.cz", "SN-2");

        loginAs(t);
        Course c = courseService.create(t.getId(), "EAR", "Enterprise");
        courseService.allocateRoom(c.getId(), r.getId());

        loginAs(s1);
        enrollmentService.enroll(s1.getId(), c.getId());
        loginAs(s2);
        enrollmentService.enroll(s2.getId(), c.getId());

        loginAs(admin);
        assertThrows(RoomAllocationException.class, () -> roomService.update(r.getId(), "T9:105", b.getId(), 1));
    }

    @Test
    void updatingCourseScheduleChecksRoomOverlapAndManageTeachers() {
        Building b = buildingService.create("T9", "Thakurova 9");
        Room r = roomService.create("T9:105", b.getId(), 30);
        Department dep = departmentService.create("KSI");
        Teacher t1 = userService.createTeacher("t1", "pw", "Jan", "Novak", "1@cvut.cz", dep.getId(), "101");
        Teacher t2 = userService.createTeacher("t2", "pw", "Petr", "Dvorak", "2@cvut.cz", dep.getId(), "102");

        loginAs(t1);
        Course c1 = courseService.create(t1.getId(), "C1", "Course 1", null, DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(11, 0));
        Course c2 = courseService.create(t1.getId(), "C2", "Course 2", null, DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(11, 0));
        courseService.allocateRoom(c1.getId(), r.getId());
        courseService.allocateRoom(c2.getId(), r.getId());

        assertThrows(RoomAllocationException.class, () ->
                courseService.update(c2.getId(), "C2", "Course 2", null, DayOfWeek.MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0)));

        assertThrows(SisException.class, () -> courseService.removeTeacher(c1.getId(), t1.getId()));
        courseService.addTeacher(c1.getId(), t2.getId());
        courseService.removeTeacher(c1.getId(), t1.getId());
        assertEquals(1, c1.getTeachers().size());
    }

    @Test
    void onlyAdminManagesUsersDepartmentsRoomsAndBuildings() {
        Building b = buildingService.create("T9", "Thakurova 9");
        User student = userService.createStudent("eva", "pw", "Eva", "Svobodova", "eva@cvut.cz", "SN-10");

        loginAs(student);

        assertThrows(AccessDeniedException.class, () -> userService.createAdmin("x", "pw", "X", "Y", "x@cvut.cz"));
        assertThrows(AccessDeniedException.class, () -> userService.findAll());
        assertThrows(AccessDeniedException.class, () -> departmentService.findAll());
        assertThrows(AccessDeniedException.class, () -> roomService.create("T9:1", b.getId(), 10));
        assertThrows(AccessDeniedException.class, () -> buildingService.delete(b.getId()));
        assertEquals(1, buildingService.findAll().size());
        assertTrue(roomService.findAll().isEmpty());
    }

    @Test
    void buildingWithEmptyRoomCannotBeDeleted() {
        Building b = buildingService.create("T9", "Thakurova 9");
        Room r = roomService.create("T9:105", b.getId(), 20);

        assertThrows(SisException.class, () -> buildingService.delete(b.getId()));

        roomService.delete(r.getId());
        buildingService.delete(b.getId());
        assertTrue(buildingService.findAll().isEmpty());
    }

    @Test
    void adminUpdatesStudentAndTeacher() {
        Department ksi = departmentService.create("KSI");
        Department kpi = departmentService.create("KPI");
        User s = userService.createStudent("eva", "pw", "Eva", "Svobodova", "eva@cvut.cz", "SN-10");
        Teacher t = userService.createTeacher("novak", "pw", "Jan", "Novak", "n@cvut.cz", ksi.getId(), "A-101");

        Student student = userService.updateStudent(s.getId(), "Eva", "Nova", "new@cvut.cz", "SN-99");
        Teacher teacher = userService.updateTeacher(t.getId(), "Jan", "Novak", "n@cvut.cz", kpi.getId(), "B-2");

        assertEquals("Nova", student.getLastName());
        assertEquals("SN-99", student.getStudentNumber());
        assertEquals(kpi, teacher.getDepartment());
        assertEquals("B-2", teacher.getOffice());
        assertThrows(NotFoundException.class,
                () -> userService.updateStudent(t.getId(), "a", "b", "c@cvut.cz", "SN-1"));
    }
}
