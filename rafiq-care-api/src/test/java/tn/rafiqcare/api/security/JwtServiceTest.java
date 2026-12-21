package tn.rafiqcare.api.security;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.TestProps;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private final JwtService jwt = new JwtService(TestProps.props());

    @Test
    void validTokenGivesBackTheUserAndRole() {
        UUID pid = UUID.randomUUID();
        AuthUser user = jwt.verify(jwt.issue(pid, "USER")).orElseThrow();
        assertEquals(pid, user.userPid());
        assertEquals("USER", user.role());
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        JwtService other = new JwtService(TestProps.props(60, "another-secret-0123456789-abcdefghij", TestProps.PEPPER));
        assertTrue(jwt.verify(other.issue(UUID.randomUUID(), "USER")).isEmpty());
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService expired = new JwtService(TestProps.props(-1, TestProps.JWT_SECRET, TestProps.PEPPER));
        assertTrue(jwt.verify(expired.issue(UUID.randomUUID(), "USER")).isEmpty());
    }

    @Test
    void garbageIsRejected() {
        assertTrue(jwt.verify("pas.un.jeton").isEmpty());
        assertTrue(jwt.verify("").isEmpty());
    }

    @Test
    void shortSecretIsRefusedAtStartup() {
        assertThrows(IllegalStateException.class,
                () -> new JwtService(TestProps.props(60, "trop-court", TestProps.PEPPER)));
    }
}
