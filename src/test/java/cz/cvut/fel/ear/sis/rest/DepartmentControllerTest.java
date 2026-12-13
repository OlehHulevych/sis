package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.dao.DepartmentDao;
import cz.cvut.fel.ear.sis.dao.TeacherDao;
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

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Not transactional, so every request commits as in the running application. */
@SpringBootTest
@AutoConfigureMockMvc
class DepartmentControllerTest {

    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor TEACHER = user("novak").roles("TEACHER");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private DepartmentDao departmentDao;
    @Autowired
    private TeacherDao teacherDao;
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
            teacherDao.findAll().forEach(teacherDao::remove);
            departmentDao.findAll().forEach(departmentDao::remove);
        });
    }

    private static String json(String name) {
        return "{\"name\": \"" + name + "\"}";
    }

    @Test
    void adminCreatesReadsUpdatesAndDeletesDepartment() throws Exception {
        mockMvc.perform(post("/departments").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json("KPI")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());
        mockMvc.perform(get("/departments").with(ADMIN))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("KPI"))
                .andExpect(jsonPath("$[1].name").value("KSI"));
        mockMvc.perform(put("/departments/{id}", department.getId()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(json("KSI2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("KSI2"));
        mockMvc.perform(delete("/departments/{id}", department.getId()).with(ADMIN))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/departments/{id}", department.getId()).with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void teacherCannotUseDepartments() throws Exception {
        mockMvc.perform(get("/departments").with(TEACHER)).andExpect(status().isForbidden());
        mockMvc.perform(post("/departments").with(TEACHER).contentType(MediaType.APPLICATION_JSON).content(json("KPI")))
                .andExpect(status().isForbidden());
    }

    @Test
    void blankNameIsBadRequest() throws Exception {
        mockMvc.perform(post("/departments").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json(" ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateNameIsConflict() throws Exception {
        mockMvc.perform(post("/departments").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json("KSI")))
                .andExpect(status().isConflict());
    }

    @Test
    void departmentWithTeachersCannotBeDeleted() throws Exception {
        tx.executeWithoutResult(s -> teacherDao.persist(new Teacher("novak", "pw", "Jan", "Novak", department)));

        mockMvc.perform(delete("/departments/{id}", department.getId()).with(ADMIN))
                .andExpect(status().isConflict());
    }
}
