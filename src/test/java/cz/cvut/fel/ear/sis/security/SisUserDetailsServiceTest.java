package cz.cvut.fel.ear.sis.security;

import cz.cvut.fel.ear.sis.dao.StudentDao;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.service.SisUserDetailsService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SisUserDetailsServiceTest {

    @Autowired
    private SisUserDetailsService userDetailsService;
    @Autowired
    private StudentDao studentDao;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void loadsUserWithRoleAuthority() {
        Student student = new Student("eva", passwordEncoder.encode("secret"), "Eva", "Svobodova", "SN-1");
        studentDao.persist(student);

        UserDetails details = userDetailsService.loadUserByUsername("eva");

        assertEquals("eva", details.getUsername());
        assertTrue(passwordEncoder.matches("secret", details.getPassword()));
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_STUDENT")));
    }

    @Test
    void unknownUserIsRejected() {
        assertThrows(UsernameNotFoundException.class,
                () -> userDetailsService.loadUserByUsername("nobody"));
    }
}
