package cz.cvut.fel.ear.sis.config;

import cz.cvut.fel.ear.sis.dao.CourseDao;
import cz.cvut.fel.ear.sis.dao.UserDao;
import cz.cvut.fel.ear.sis.model.Role;
import cz.cvut.fel.ear.sis.model.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Uses its own database, so the committed seed data does not leak into other tests. */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:seed;DB_CLOSE_DELAY=-1",
        "sis.seed.enabled=true",
        "sis.seed.password=test-password"
})
@Transactional
class DataSeederTest {

    @Autowired
    private DataSeeder seeder;
    @Autowired
    private UserDao userDao;
    @Autowired
    private CourseDao courseDao;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void seedsAdminWithEncodedPassword() {
        User admin = userDao.findByUsername("admin");

        assertEquals(Role.ADMIN, admin.getRole());
        assertTrue(passwordEncoder.matches("test-password", admin.getPassword()));
        assertEquals(3, courseDao.findAll().size());
    }

    @Test
    void runningAgainDoesNotDuplicateData() {
        int users = userDao.findAll().size();

        seeder.run(new DefaultApplicationArguments());

        assertEquals(users, userDao.findAll().size());
        assertEquals(3, courseDao.findAll().size());
    }
}
