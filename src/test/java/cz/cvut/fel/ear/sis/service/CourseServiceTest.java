package cz.cvut.fel.ear.sis.service;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.exception.RoomAllocationException;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Teacher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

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

    private Teacher teacher;
    private Room room;

    @BeforeEach
    void setUp() {
        Department department = new Department("KSI");
        departmentDao.persist(department);
        Building building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        teacher = new Teacher("teacher", "pw", "Jan", "Novak", department);
        teacherDao.persist(teacher);
        room = new Room("T9:105", building, 30);
        roomDao.persist(room);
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
}
