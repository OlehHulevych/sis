package cz.cvut.fel.ear.sis.rest;

import com.jayway.jsonpath.JsonPath;
import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.model.Course;
import cz.cvut.fel.ear.sis.model.Department;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Students and teachers. Not transactional, so every request commits as in the running application. */
@SpringBootTest
@AutoConfigureMockMvc
class UserControllersTest {

    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor STUDENT = user("someone").roles("STUDENT");

    private static final String STUDENT_JSON = """
            {"username": "eva", "password": "secret", "firstName": "Eva", "lastName": "Svobodova",
             "email": "eva@cvut.cz"}""";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private UserDao userDao;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private TransactionTemplate tx;

    private Department department;

    @BeforeEach
    void setUp() {
        department = new Department("KSI");
        tx.executeWithoutResult(s -> departmentDao.persist(department));
    }

    @AfterEach
    void tearDown() {
        tx.executeWithoutResult(s -> {
            courseDao.findAll().forEach(courseDao::remove);
            userDao.findAll().forEach(userDao::remove);
            departmentDao.findAll().forEach(departmentDao::remove);
        });
    }

    private long create(String url, String body) throws Exception {
        String response = mockMvc.perform(post(url).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private String teacherJson() {
        return """
                {"username": "novak", "password": "secret", "firstName": "Jan", "lastName": "Novak",
                 "departmentId": %d, "office": "A-101"}""".formatted(department.getId());
    }

    @Test
    void createdStudentCanLogIn() throws Exception {
        create("/students", STUDENT_JSON);

        mockMvc.perform(get("/me/courses").with(httpBasic("eva", "secret")))
                .andExpect(status().isOk());
    }

    @Test
    void studentNumberIsGeneratedAndCannotBeChosen() throws Exception {
        long eva = create("/students", STUDENT_JSON);
        long adam = create("/students", STUDENT_JSON.replace("\"eva\"", "\"adam\"")
                .replace("}", ", \"studentNumber\": \"S999999\"}"));

        mockMvc.perform(get("/students/{id}", eva).with(ADMIN))
                .andExpect(jsonPath("$.studentNumber").value("S%06d".formatted(eva)));
        mockMvc.perform(get("/students/{id}", adam).with(ADMIN))
                .andExpect(jsonPath("$.studentNumber").value("S%06d".formatted(adam)));
    }

    @Test
    void adminReadsUpdatesAndDeletesStudent() throws Exception {
        long id = create("/students", STUDENT_JSON);

        mockMvc.perform(get("/students").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("eva"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mockMvc.perform(put("/students/{id}", id).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Eva", "lastName": "Nova", "studentNumber": "S999999"}"""))
                .andExpect(status().isOk());
        mockMvc.perform(get("/students/{id}", id).with(ADMIN))
                .andExpect(jsonPath("$.lastName").value("Nova"))
                .andExpect(jsonPath("$.studentNumber").value("S%06d".formatted(id)));
        mockMvc.perform(delete("/students/{id}", id).with(ADMIN)).andExpect(status().isNoContent());
        mockMvc.perform(get("/students/{id}", id).with(ADMIN)).andExpect(status().isNotFound());
    }

    @Test
    void adminReadsUpdatesAndDeletesTeacher() throws Exception {
        long id = create("/teachers", teacherJson());

        mockMvc.perform(get("/teachers").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].departmentName").value("KSI"))
                .andExpect(jsonPath("$[0].password").doesNotExist());
        mockMvc.perform(put("/teachers/{id}", id).with(ADMIN).contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Jan", "lastName": "Novak", "departmentId": %d, "office": "B-2"}"""
                        .formatted(department.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.office").value("B-2"));
        mockMvc.perform(delete("/teachers/{id}", id).with(ADMIN)).andExpect(status().isNoContent());
        mockMvc.perform(get("/teachers/{id}", id).with(ADMIN)).andExpect(status().isNotFound());
    }

    @Test
    void onlyTeacherOfACourseCannotBeDeleted() throws Exception {
        long id = create("/teachers", teacherJson());
        tx.executeWithoutResult(s -> courseDao.persist(
                new Course("EAR", "Enterprise Architectures", (Teacher) userDao.find(id))));

        mockMvc.perform(delete("/teachers/{id}", id).with(ADMIN)).andExpect(status().isConflict());
    }

    @Test
    void teacherCannotBeAccessedAsStudent() throws Exception {
        long id = create("/teachers", teacherJson());

        mockMvc.perform(get("/students/{id}", id).with(ADMIN)).andExpect(status().isNotFound());
        mockMvc.perform(delete("/students/{id}", id).with(ADMIN)).andExpect(status().isNotFound());
        mockMvc.perform(get("/teachers/{id}", id).with(ADMIN)).andExpect(status().isOk());
    }

    @Test
    void takenUsernameIsConflict() throws Exception {
        create("/students", STUDENT_JSON);

        mockMvc.perform(post("/students").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(STUDENT_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Username 'eva' is already taken"));
    }

    @Test
    void invalidStudentIsBadRequest() throws Exception {
        mockMvc.perform(post("/students").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content("""
                        {"username": "eva", "password": "", "firstName": "Eva", "lastName": "S",
                         "email": "not-an-email"}"""))
                .andExpect(status().isBadRequest());
    }

    @Test
    void studentCannotManageUsers() throws Exception {
        mockMvc.perform(get("/students").with(STUDENT)).andExpect(status().isForbidden());
        mockMvc.perform(get("/teachers").with(STUDENT)).andExpect(status().isForbidden());
        mockMvc.perform(post("/students").with(STUDENT).contentType(MediaType.APPLICATION_JSON).content(STUDENT_JSON))
                .andExpect(status().isForbidden());
    }
}
