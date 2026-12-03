package cz.cvut.fel.ear.sis.config;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.model.Teacher;
import cz.cvut.fel.ear.sis.model.User;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

/**
 * Inserts development data on startup when {@code sis.seed.enabled=true}. Does nothing if the
 * admin already exists. It writes through the DAOs, because nobody is logged in at startup.
 */
@Component
@ConditionalOnProperty(name = "sis.seed.enabled", havingValue = "true")
public class DataSeeder implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(DataSeeder.class);

    private final UserDao userDao;
    private final TeacherDao teacherDao;
    private final StudentDao studentDao;
    private final DepartmentDao departmentDao;
    private final BuildingDao buildingDao;
    private final RoomDao roomDao;
    private final CourseDao courseDao;
    private final PasswordEncoder passwordEncoder;
    private final String password;

    public DataSeeder(UserDao userDao, TeacherDao teacherDao, StudentDao studentDao,
                      DepartmentDao departmentDao, BuildingDao buildingDao, RoomDao roomDao,
                      CourseDao courseDao, PasswordEncoder passwordEncoder,
                      @Value("${sis.seed.password}") String password) {
        this.userDao = userDao;
        this.teacherDao = teacherDao;
        this.studentDao = studentDao;
        this.departmentDao = departmentDao;
        this.buildingDao = buildingDao;
        this.roomDao = roomDao;
        this.courseDao = courseDao;
        this.passwordEncoder = passwordEncoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (userDao.findByUsername("admin") != null) {
            LOG.info("Seed data already present, skipping");
            return;
        }
        userDao.persist(User.admin("admin", passwordEncoder.encode(password), "System", "Admin"));

        Department department = new Department("KSI");
        departmentDao.persist(department);
        Teacher novak = teacher("novak", "Jan", "Novak", department);
        Teacher dvorak = teacher("dvorak", "Petr", "Dvorak", department);

        student("eva", "Eva", "Svobodova", "SN-001");
        student("adam", "Adam", "Novy", "SN-002");
        student("petr", "Petr", "Cerny", "SN-003");

        Building building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        // The small room makes the "course is full" case easy to try: two students fill it.
        Room smallRoom = room("T9:105", building, 2);
        Room largeRoom = room("T9:301", building, 30);

        course("EAR", "Enterprise Applications", novak, DayOfWeek.MONDAY, LocalTime.of(9, 15), smallRoom);
        course("OMO", "Object Modelling", dvorak, DayOfWeek.TUESDAY, LocalTime.of(11, 0), largeRoom);
        // No room yet and overlapping EAR, so allocating T9:105 to it shows the time conflict.
        course("WA2", "Web Applications", novak, DayOfWeek.MONDAY, LocalTime.of(10, 0), null);

        LOG.info("Seed data inserted");
    }

    private Teacher teacher(String username, String firstName, String lastName, Department department) {
        Teacher teacher = new Teacher(username, passwordEncoder.encode(password), firstName, lastName, department);
        teacherDao.persist(teacher);
        return teacher;
    }

    private void student(String username, String firstName, String lastName, String studentNumber) {
        studentDao.persist(new Student(username, passwordEncoder.encode(password),
                firstName, lastName, studentNumber));
    }

    private Room room(String name, Building building, int capacity) {
        Room room = new Room(name, building, capacity);
        roomDao.persist(room);
        return room;
    }

    private void course(String code, String name, Teacher teacher, DayOfWeek day, LocalTime start, Room room) {
        Course course = new Course(code, name, teacher);
        course.setSchedule(day, start, start.plusMinutes(90));
        course.setRoom(room);
        courseDao.persist(course);
    }
}
