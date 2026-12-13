package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.model.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Update, delete, teachers and search. Not transactional, so every request commits as in the running application. */
@SpringBootTest
@AutoConfigureMockMvc
class CourseManagementControllerTest {

    private static final RequestPostProcessor OWNER = httpBasic("owner", "pw");
    private static final RequestPostProcessor OTHER = httpBasic("other", "pw");
    private static final RequestPostProcessor STUDENT = httpBasic("eva", "pw");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private UserDao userDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private TransactionTemplate tx;

    private Teacher owner;
    private Teacher other;
    private Course monday;
    private Course tuesday;

    @BeforeEach
    void setUp() {
        tx.executeWithoutResult(s -> {
            Department department = new Department("KSI");
            departmentDao.persist(department);
            Building building = new Building("T9", "Thakurova 9");
            buildingDao.persist(building);
            Room room = new Room("T9:105", building, 1);
            roomDao.persist(room);
            owner = new Teacher("owner", passwordEncoder.encode("pw"), "Jan", "Novak", department);
            userDao.persist(owner);
            other = new Teacher("other", passwordEncoder.encode("pw"), "Petr", "Dvorak", department);
            userDao.persist(other);
            monday = course("EAR", "Enterprise Architectures", owner, room, DayOfWeek.MONDAY);
            tuesday = course("OMO", "Object Modelling", owner, room, DayOfWeek.TUESDAY);
            Student student = new Student("eva", passwordEncoder.encode("pw"), "Eva", "Svobodova", "SN-1");
            userDao.persist(student);
        });
    }

    private Course course(String code, String name, Teacher teacher, Room room, DayOfWeek day) {
        Course course = new Course(code, name, teacher);
        course.setRoom(room);
        course.setSchedule(day, LocalTime.of(9, 0), LocalTime.of(10, 30));
        courseDao.persist(course);
        return course;
    }

    @AfterEach
    void tearDown() {
        tx.executeWithoutResult(s -> {
            courseDao.findAll().forEach(courseDao::remove);
            userDao.findAll().forEach(userDao::remove);
            departmentDao.findAll().forEach(departmentDao::remove);
            roomDao.findAll().forEach(roomDao::remove);
            buildingDao.findAll().forEach(buildingDao::remove);
        });
    }

    private static String json(String code, String day, String start, String end) {
        return """
                {"code": "%s", "name": "Renamed", "dayOfWeek": "%s", "startTime": "%s", "endTime": "%s"}"""
                .formatted(code, day, start, end);
    }

    private org.springframework.test.web.servlet.ResultActions update(Course course, RequestPostProcessor who,
                                                                     String body) throws Exception {
        return mockMvc.perform(put("/courses/{id}", course.getId()).with(who)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void teacherUpdatesOwnCourse() throws Exception {
        update(monday, OWNER, json("EAR2", "FRIDAY", "12:00", "13:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("EAR2"))
                .andExpect(jsonPath("$.dayOfWeek").value("FRIDAY"))
                .andExpect(jsonPath("$.roomName").value("T9:105"));
    }

    @Test
    void otherTeacherAndStudentCannotChangeCourse() throws Exception {
        String body = json("EAR", "FRIDAY", "12:00", "13:00");
        update(monday, OTHER, body).andExpect(status().isForbidden());
        update(monday, STUDENT, body).andExpect(status().isForbidden());
        mockMvc.perform(delete("/courses/{id}", monday.getId()).with(OTHER)).andExpect(status().isForbidden());
        mockMvc.perform(put("/courses/{id}/teachers/{t}", monday.getId(), other.getId()).with(OTHER))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateIntoOccupiedRoomTimeIsConflict() throws Exception {
        update(tuesday, OWNER, json("OMO", "MONDAY", "10:00", "11:00")).andExpect(status().isConflict());

        mockMvc.perform(get("/courses/{id}", tuesday.getId()).with(OWNER))
                .andExpect(jsonPath("$.dayOfWeek").value("TUESDAY"));
    }

    @Test
    void duplicateCodeIsConflict() throws Exception {
        update(tuesday, OWNER, json("EAR", "TUESDAY", "09:00", "10:30")).andExpect(status().isConflict());
    }

    @Test
    void incompleteOrReversedScheduleIsBadRequest() throws Exception {
        update(monday, OWNER, "{\"code\": \"EAR\", \"name\": \"X\", \"dayOfWeek\": \"MONDAY\"}")
                .andExpect(status().isBadRequest());
        update(monday, OWNER, json("EAR", "MONDAY", "11:00", "10:00")).andExpect(status().isBadRequest());
        mockMvc.perform(post("/courses").with(OWNER).contentType(MediaType.APPLICATION_JSON)
                        .content(json("NEW", "MONDAY", "11:00", "11:00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletingCourseRemovesItsEnrollments() throws Exception {
        mockMvc.perform(post("/courses/{id}/enrollments", monday.getId()).with(STUDENT))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/courses/{id}", monday.getId()).with(OWNER)).andExpect(status().isNoContent());

        mockMvc.perform(get("/courses/{id}", monday.getId()).with(OWNER)).andExpect(status().isNotFound());
        mockMvc.perform(get("/me/courses").with(STUDENT)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void teachersCanBeAddedAndRemovedButNotTheLastOne() throws Exception {
        Long course = monday.getId();
        mockMvc.perform(delete("/courses/{id}/teachers/{t}", course, owner.getId()).with(OWNER))
                .andExpect(status().isConflict());
        mockMvc.perform(put("/courses/{id}/teachers/{t}", course, other.getId()).with(OWNER))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/teachers/{t}/courses", other.getId()).with(OTHER))
                .andExpect(jsonPath("$[0].code").value("EAR"));
        mockMvc.perform(delete("/courses/{id}/teachers/{t}", course, owner.getId()).with(OTHER))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/teachers/{t}/courses", owner.getId()).with(OWNER))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void searchFiltersSortsAndPages() throws Exception {
        mockMvc.perform(get("/courses").with(STUDENT).param("name", "object"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("OMO"));
        mockMvc.perform(get("/courses").with(STUDENT).param("sortBy", "code").param("ascending", "false"))
                .andExpect(jsonPath("$[0].code").value("OMO"))
                .andExpect(jsonPath("$[1].code").value("EAR"));
        mockMvc.perform(get("/courses").with(STUDENT).param("offset", "1").param("limit", "1"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("OMO"));
        mockMvc.perform(get("/courses").with(STUDENT).param("teacherId", other.getId().toString()))
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(post("/courses/{id}/enrollments", monday.getId()).with(STUDENT))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/courses").with(STUDENT).param("hasFreeCapacity", "true"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].code").value("OMO"));
    }
}
