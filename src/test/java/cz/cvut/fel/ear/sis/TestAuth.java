package cz.cvut.fel.ear.sis;

import cz.cvut.fel.ear.sis.model.User;
import cz.cvut.fel.ear.sis.security.UserDetailsImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

/** Puts a persisted user into the security context, so secured service methods can be tested. */
public final class TestAuth {

    private TestAuth() {
    }

    /** The user must already be persisted, because the id is copied when the principal is created. */
    public static void loginAs(User user) {
        UserDetailsImpl details = new UserDetailsImpl(user);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }

    public static void logout() {
        SecurityContextHolder.clearContext();
    }
}
