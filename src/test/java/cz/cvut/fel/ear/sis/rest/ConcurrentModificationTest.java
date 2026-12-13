package cz.cvut.fel.ear.sis.rest;

import cz.cvut.fel.ear.sis.exception.SisException;
import cz.cvut.fel.ear.sis.model.Student;
import cz.cvut.fel.ear.sis.security.UserDetailsImpl;
import cz.cvut.fel.ear.sis.service.EnrollmentService;
import jakarta.persistence.OptimisticLockException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A real race cannot be reproduced reliably, so the service is mocked to fail the way a lost race does. */
@SpringBootTest
@AutoConfigureMockMvc
class ConcurrentModificationTest {

    @Autowired
    private MockMvc mockMvc;
    @MockitoBean
    private EnrollmentService enrollmentService;

    private void expectConflict(RuntimeException failure) throws Exception {
        when(enrollmentService.enroll(any(), any())).thenThrow(failure);
        UserDetailsImpl student = new UserDetailsImpl(new Student("eva", "pw", "Eva", "Svobodova", "SN-1"));

        mockMvc.perform(post("/courses/{id}/enrollments", 1).with(user(student)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void springOptimisticLockingFailureIsConflict() throws Exception {
        expectConflict(new ObjectOptimisticLockingFailureException("Course", 1L));
    }

    @Test
    void jpaOptimisticLockExceptionIsConflict() throws Exception {
        expectConflict(new OptimisticLockException());
    }

    @Test
    void generalBusinessRuleViolationIsConflict() throws Exception {
        expectConflict(new SisException("Username 'eva' is already taken"));
    }
}
