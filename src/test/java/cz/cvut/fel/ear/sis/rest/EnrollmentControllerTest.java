package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.model.Teacher;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EnrollmentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private TeacherDao teacherDao;
    @Autowired
    private StudentDao studentDao;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private EntityManager em;

    private Course course;

    @BeforeEach
    void setUp() {
        Department department = new Department("KSI");
        departmentDao.persist(department);
        Building building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        Room room = new Room("T9:105", building, 1);
        roomDao.persist(room);
        Teacher teacher = new Teacher("teacher", passwordEncoder.encode("pw"), "Jan", "Novak", department);
        teacherDao.persist(teacher);
        studentDao.persist(new Student("eva", passwordEncoder.encode("pw"), "Eva", "Svobodova", "SN-1"));
        studentDao.persist(new Student("adam", passwordEncoder.encode("pw"), "Adam", "Novy", "SN-2"));

        course = new Course("EAR", "Enterprise Applications", teacher);
        course.setRoom(room);
        courseDao.persist(course);
    }

    @Test
    void studentEnrollsInCourse() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseCode").value("EAR"));
    }

    /** A real request starts with an empty persistence context, so the course is loaded from the database. */
    @Test
    void studentEnrollsInCourseNotYetLoaded() throws Exception {
        em.flush();
        em.clear();

        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated());
    }

    @Test
    void enrollingTwiceIsConflict() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isConflict());
    }

    @Test
    void fullCourseIsConflict() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("adam", "pw")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void unknownCourseIsNotFound() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", 999999L).with(httpBasic("eva", "pw")))
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousUserIsUnauthorized() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordIsUnauthorized() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void teacherCannotEnroll() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("teacher", "pw")))
                .andExpect(status().isForbidden());
    }

    @Test
    void studentSeesOwnCourses() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/me/courses").with(httpBasic("eva", "pw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("EAR"))
                .andExpect(jsonPath("$[0].roomName").value("T9:105"));
    }

    @Test
    void studentCancelsEnrollment() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/me/courses").with(httpBasic("eva", "pw")))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void cancellingWithoutEnrollmentIsConflict() throws Exception {
        mockMvc.perform(delete("/courses/{id}/enrollments", course.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isConflict());
    }
}
