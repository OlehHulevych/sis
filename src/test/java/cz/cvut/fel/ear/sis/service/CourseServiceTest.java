package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Teacher;
import cz.cvut.fel.ear.sis.model.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static cz.cvut.fel.ear.sis.TestAuth.loginAs;
import static cz.cvut.fel.ear.sis.TestAuth.logout;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class CourseServiceTest {

    @Autowired
    private CourseService courseService;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private TeacherDao teacherDao;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private UserDao userDao;

    private Department department;
    private Teacher teacher;
    private Room room;

    @BeforeEach
    void setUp() {
        department = new Department("KSI");
        departmentDao.persist(department);
        Building building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        teacher = newTeacher("teacher");
        room = new Room("T9:105", building, 30);
        roomDao.persist(room);
        loginAs(teacher);
    }

    @AfterEach
    void tearDown() {
        logout();
    }

    private Teacher newTeacher(String username) {
        Teacher newTeacher = new Teacher(username, "pw", "Jan", "Novak", department);
        teacherDao.persist(newTeacher);
        return newTeacher;
    }

    private Course courseAt(String code, int fromHour, int toHour) {
        Course course = courseService.create(teacher.getId(), code, "Course " + code);
        course.setSchedule(DayOfWeek.MONDAY, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0));
        return course;
    }

    @Test
    void allocatesFreeRoom() {
        Course course = courseAt("A", 9, 11);

        courseService.allocateRoom(course.getId(), room.getId());

        assertSame(room, course.getRoom());
    }

    @Test
    void rejectsOverlappingCourseInTheSameRoom() {
        Course first = courseAt("A", 9, 11);
        Course second = courseAt("B", 10, 12);
        courseService.allocateRoom(first.getId(), room.getId());

        assertThrows(RoomAllocationException.class, () -> courseService.allocateRoom(second.getId(), room.getId()));
    }

    @Test
    void allowsBackToBackCoursesInTheSameRoom() {
        Course first = courseAt("A", 9, 11);
        Course second = courseAt("B", 11, 13);
        courseService.allocateRoom(first.getId(), room.getId());

        assertDoesNotThrow(() -> courseService.allocateRoom(second.getId(), room.getId()));
    }

    @Test
    void findsCoursesOfTeacherOrderedByName() {
        courseAt("B", 9, 10);
        courseAt("A", 10, 11);
        courseDao.findAll();

        var courses = courseService.findByTeacher(teacher.getId());

        assertEquals(2, courses.size());
        assertEquals("A", courses.get(0).getCode());
    }

    @Test
    void teacherCannotAllocateRoomOnForeignCourse() {
        Course course = courseAt("A", 9, 11);
        loginAs(newTeacher("other"));

        assertThrows(AccessDeniedException.class, () -> courseService.allocateRoom(course.getId(), room.getId()));
    }

    @Test
    void coTeacherCanAllocateRoom() {
        Course course = courseAt("A", 9, 11);
        Teacher coTeacher = newTeacher("coteacher");
        course.addTeacher(coTeacher);
        loginAs(coTeacher);

        assertDoesNotThrow(() -> courseService.allocateRoom(course.getId(), room.getId()));
    }

    @Test
    void adminCanAllocateRoomOnAnyCourse() {
        Course course = courseAt("A", 9, 11);
        User admin = User.admin("admin", "pw", "Ad", "Min");
        userDao.persist(admin);
        loginAs(admin);

        assertDoesNotThrow(() -> courseService.allocateRoom(course.getId(), room.getId()));
    }

    @Test
    void teacherCannotCreateCourseForAnotherTeacher() {
        Teacher other = newTeacher("other");

        assertThrows(AccessDeniedException.class, () -> courseService.create(other.getId(), "X", "Foreign course"));
    }
}
