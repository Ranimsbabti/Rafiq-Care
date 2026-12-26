package tn.rafiqcare.api.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import tn.rafiqcare.api.TestProps;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Le filtre ne donne une identité que pour un jeton valide ; sinon la route protégée répondra 401. */
class JwtAuthFilterTest {

    private final JwtService jwt = new JwtService(TestProps.props());
    private final JwtAuthFilter filter = new JwtAuthFilter(jwt);

    @BeforeEach
    @AfterEach
    void clean() {
        SecurityContextHolder.clearContext();
    }

    private Authentication run(String authorizationHeader) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        if (authorizationHeader != null) {
            request.addHeader("Authorization", authorizationHeader);
        }
        filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
        return SecurityContextHolder.getContext().getAuthentication();
    }

    @Test
    void noHeaderGivesNoIdentity() throws Exception {
        assertNull(run(null));
    }

    @Test
    void garbageTokenGivesNoIdentity() throws Exception {
        assertNull(run("Bearer faux.jeton.ici"));
    }

    @Test
    void tokenWrappedInQuotesIsRejected() throws Exception {
        String token = jwt.issue(UUID.randomUUID(), "USER");
        assertNull(run("Bearer \"" + token + "\""));
    }

    @Test
    void validTokenGivesTheOwnerIdentity() throws Exception {
        UUID pid = UUID.randomUUID();
        Authentication auth = run("Bearer " + jwt.issue(pid, "USER"));
        assertNotNull(auth);
        AuthUser user = (AuthUser) auth.getPrincipal();
        assertEquals(pid, user.userPid());
        assertTrue(auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER")));
    }
}