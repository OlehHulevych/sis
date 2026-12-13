package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.dao.BuildingDao;
import cz.cvut.fel.ear.sis.dao.RoomDao;
import cz.cvut.fel.ear.sis.model.Building;
import cz.cvut.fel.ear.sis.model.Room;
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
class BuildingControllerTest {

    private static final RequestPostProcessor ADMIN = user("admin").roles("ADMIN");
    private static final RequestPostProcessor STUDENT = user("eva").roles("STUDENT");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private BuildingDao buildingDao;
    @Autowired
    private RoomDao roomDao;
    @Autowired
    private TransactionTemplate tx;

    private Building building;

    @BeforeEach
    void setUp() {
        building = new Building("T9", "Thakurova 9");
        tx.executeWithoutResult(s -> buildingDao.persist(building));
    }

    @AfterEach
    void tearDown() {
        tx.executeWithoutResult(s -> {
            roomDao.findAll().forEach(roomDao::remove);
            buildingDao.findAll().forEach(buildingDao::remove);
        });
    }

    private static String json(String name) {
        return "{\"name\": \"" + name + "\", \"address\": \"Praha\"}";
    }

    @Test
    void anyLoggedInUserReadsBuildings() throws Exception {
        mockMvc.perform(get("/buildings").with(STUDENT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("T9"));
        mockMvc.perform(get("/buildings/{id}", building.getId()).with(STUDENT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.address").value("Thakurova 9"));
    }

    @Test
    void anonymousUserIsUnauthorized() throws Exception {
        mockMvc.perform(get("/buildings")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminCreatesUpdatesAndDeletesBuilding() throws Exception {
        mockMvc.perform(post("/buildings").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json("KN")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("KN"));
        mockMvc.perform(put("/buildings/{id}", building.getId()).with(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(json("T2")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("T2"));
        mockMvc.perform(delete("/buildings/{id}", building.getId()).with(ADMIN))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/buildings/{id}", building.getId()).with(ADMIN))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotChangeBuildings() throws Exception {
        mockMvc.perform(post("/buildings").with(STUDENT).contentType(MediaType.APPLICATION_JSON).content(json("KN")))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/buildings/{id}", building.getId()).with(STUDENT)
                        .contentType(MediaType.APPLICATION_JSON).content(json("T2")))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/buildings/{id}", building.getId()).with(STUDENT))
                .andExpect(status().isForbidden());
    }

    @Test
    void blankNameIsBadRequest() throws Exception {
        mockMvc.perform(post("/buildings").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json(" ")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void duplicateNameIsConflict() throws Exception {
        mockMvc.perform(post("/buildings").with(ADMIN).contentType(MediaType.APPLICATION_JSON).content(json("T9")))
                .andExpect(status().isConflict());
    }

    @Test
    void buildingWithRoomsCannotBeDeleted() throws Exception {
        tx.executeWithoutResult(s -> roomDao.persist(new Room("T9:105", building, 30)));

        mockMvc.perform(delete("/buildings/{id}", building.getId()).with(ADMIN))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }
}
