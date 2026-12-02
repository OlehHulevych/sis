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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class CourseControllerTest {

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

    private Teacher teacher;
    private Room room;
    private Course ownCourse;
    private Course clashingCourse;

    @BeforeEach
    void setUp() {
        Department department = new Department("KSI");
        departmentDao.persist(department);
        Building building = new Building("T9", "Thakurova 9, Praha");
        buildingDao.persist(building);
        room = new Room("T9:105", building, 30);
        roomDao.persist(room);

        teacher = new Teacher("teacher", passwordEncoder.encode("pw"), "Jan", "Novak", department);
        teacherDao.persist(teacher);
        teacherDao.persist(new Teacher("other", passwordEncoder.encode("pw"), "Petr", "Dvorak", department));
        studentDao.persist(new Student("eva", passwordEncoder.encode("pw"), "Eva", "Svobodova", "SN-1"));

        ownCourse = course("OWN", "Own course", DayOfWeek.TUESDAY, 9, 11);
        Course busy = course("BUSY", "Busy course", DayOfWeek.MONDAY, 9, 11);
        busy.setRoom(room);
        clashingCourse = course("CLASH", "Clashing course", DayOfWeek.MONDAY, 10, 12);
    }

    private Course course(String code, String name, DayOfWeek day, int from, int to) {
        Course course = new Course(code, name, teacher);
        course.setSchedule(day, LocalTime.of(from, 0), LocalTime.of(to, 0));
        courseDao.persist(course);
        return course;
    }

    private static String roomRequest(Long roomId) {
        return "{\"roomId\": " + roomId + "}";
    }

    @Test
    void teacherCreatesCourse() throws Exception {
        String body = """
                {"code": "NEW", "name": "New course", "description": "About it",
                 "dayOfWeek": "WEDNESDAY", "startTime": "09:00", "endTime": "11:00"}
                """;

        mockMvc.perform(post("/courses").with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("NEW"))
                .andExpect(jsonPath("$.dayOfWeek").value("WEDNESDAY"))
                .andExpect(jsonPath("$.roomName").doesNotExist());
    }

    @Test
    void studentCannotCreateCourse() throws Exception {
        mockMvc.perform(post("/courses").with(httpBasic("eva", "pw"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"X\", \"name\": \"X\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void blankCodeIsBadRequest() throws Exception {
        mockMvc.perform(post("/courses").with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\": \"\", \"name\": \"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void teacherAllocatesRoomOnOwnCourse() throws Exception {
        mockMvc.perform(put("/courses/{id}/room", ownCourse.getId()).with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(roomRequest(room.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roomName").value("T9:105"));
    }

    @Test
    void otherTeacherCannotAllocateRoom() throws Exception {
        mockMvc.perform(put("/courses/{id}/room", ownCourse.getId()).with(httpBasic("other", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(roomRequest(room.getId())))
                .andExpect(status().isForbidden());
    }

    @Test
    void overlappingCourseInTheSameRoomIsConflict() throws Exception {
        mockMvc.perform(put("/courses/{id}/room", clashingCourse.getId()).with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(roomRequest(room.getId())))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownRoomIsNotFound() throws Exception {
        mockMvc.perform(put("/courses/{id}/room", ownCourse.getId()).with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content(roomRequest(999999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingRoomIdIsBadRequest() throws Exception {
        mockMvc.perform(put("/courses/{id}/room", ownCourse.getId()).with(httpBasic("teacher", "pw"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentListsCoursesOrderedByName() throws Exception {
        mockMvc.perform(get("/courses").with(httpBasic("eva", "pw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].name").value("Busy course"))
                .andExpect(jsonPath("$[2].name").value("Own course"));
    }

    @Test
    void studentReadsCourseDetail() throws Exception {
        mockMvc.perform(get("/courses/{id}", ownCourse.getId()).with(httpBasic("eva", "pw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OWN"));
    }

    @Test
    void unknownCourseIsNotFound() throws Exception {
        mockMvc.perform(get("/courses/{id}", 999999L).with(httpBasic("eva", "pw")))
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousUserIsUnauthorized() throws Exception {
        mockMvc.perform(get("/courses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listsCoursesOfTeacher() throws Exception {
        mockMvc.perform(get("/teachers/{id}/courses", teacher.getId()).with(httpBasic("teacher", "pw")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
    }
}
