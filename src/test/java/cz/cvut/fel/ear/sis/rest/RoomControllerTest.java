package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
import cz.cvut.fel.ear.sis.model.Room;
import cz.cvut.fel.ear.sis.model.Teacher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.support.TransactionTemplate;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Not transactional, so every request commits as in the running application. */
@SpringBootTest
@AutoConfigureMockMvc
class RoomControllerTest {

    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor TEACHER = user("novak").roles("TEACHER");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private TeacherDao teacherDao;
    @Autowired
    private TransactionTemplate tx;

    private Building building;
    private Room room;

    @BeforeEach
    void setUp() {
        tx.executeWithoutResult(s -> {
            building = new Building("T9", "Thakurova 9");
            buildingDao.persist(building);
            room = new Room("T9:105", building, 30);
            roomDao.persist(room);
        });
    }

    @AfterEach
    void tearDown() {
        tx.executeWithoutResult(s -> {
            courseDao.findAll().forEach(courseDao::remove);
            teacherDao.findAll().forEach(teacherDao::remove);
            departmentDao.findAll().forEach(departmentDao::remove);
            roomDao.findAll().forEach(roomDao::remove);
            buildingDao.findAll().forEach(buildingDao::remove);
        });
    }

    private static String json(String name, Long buildingId, int capacity) {
        return "{\"name\": \"%s\", \"buildingId\": %d, \"capacity\": %d}".formatted(name, buildingId, capacity);
    }

    @Test
    void anyLoggedInUserReadsRooms() throws Exception {
        mockMvc.perform(get("/rooms").with(TEACHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T9:105"))
                .andExpect(jsonPath("$[0].buildingName").value("T9"));
        mockMvc.perform(get("/rooms/{id}", room.getId()).with(TEACHER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacity").value(30));
    }

    @Test
    void adminCreatesUpdatesAndDeletesRoom() throws Exception {
        mockMvc.perform(post("/rooms").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:301", building.getId(), 60)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.buildingName").value("T9"));
        mockMvc.perform(put("/rooms/{id}", room.getId()).with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:106", building.getId(), 25)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("T9:106"))
                .andExpect(jsonPath("$.capacity").value(25));
        mockMvc.perform(delete("/rooms/{id}", room.getId()).with(ADMIN))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/rooms/{id}", room.getId()).with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherCannotChangeRooms() throws Exception {
        mockMvc.perform(post("/rooms").with(TEACHER).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:301", building.getId(), 60)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/rooms/{id}", room.getId()).with(TEACHER))
                .andExpect(status().isForbidden());
    }

    @Test
    void nonPositiveCapacityIsBadRequest() throws Exception {
        mockMvc.perform(post("/rooms").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:301", building.getId(), 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownBuildingIsNotFound() throws Exception {
        mockMvc.perform(post("/rooms").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:301", -1L, 60)))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateNameIsConflict() throws Exception {
        mockMvc.perform(post("/rooms").with(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content(json("T9:105", building.getId(), 60)))
                .andExpect(status().isConflict());
    }

    @Test
    void roomWithCourseCannotBeDeleted() throws Exception {
        tx.executeWithoutResult(s -> {
            Department department = new Department("KSI");
            departmentDao.persist(department);
            Teacher teacher = new Teacher("novak", "pw", "Jan", "Novak", department);
            teacherDao.persist(teacher);
            Course course = new Course("EAR", "Enterprise Architectures", teacher);
            course.setRoom(roomDao.find(room.getId()));
            courseDao.persist(course);
        });

        mockMvc.perform(delete("/rooms/{id}", room.getId()).with(ADMIN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }
}
