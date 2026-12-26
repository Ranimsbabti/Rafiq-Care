package tn.rafiqcare.api.staff;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import tn.rafiqcare.api.TestProps;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.JwtService;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffAuthDtos.LoginResponse;
import tn.rafiqcare.api.staff.StaffRepository.StaffRow;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class StaffAuthServiceTest {

    private final StaffRepository repo = mock(StaffRepository.class);
    private final JwtService jwt = new JwtService(TestProps.props());
    private final StaffAuthService service = new StaffAuthService(repo, jwt);
    private final String hash = new BCryptPasswordEncoder().encode("MotDePasseDemo1");

    private void account(boolean active) {
        when(repo.findByLogin("cr-01@chifaa.test"))
                .thenReturn(Optional.of(new StaffRow("CR-01", "cr-01@chifaa.test", hash, "Clinical reviewer", active)));
    }

    @Test
    void goodPasswordGivesAStaffToken() {
        account(true);
        LoginResponse r = service.login(" CR-01@chifaa.test ", "MotDePasseDemo1");
        assertEquals("CR-01", r.staffId());
        StaffUser u = jwt.verifyStaff(r.token()).orElseThrow();
        assertEquals("Clinical reviewer", u.role());
    }

    @Test
    void staffTokenIsNotAUserToken() {
        account(true);
        String token = service.login("cr-01@chifaa.test", "MotDePasseDemo1").token();
        assertTrue(jwt.verify(token).isEmpty());
        assertTrue(jwt.verifyStaff(jwt.issue(UUID.randomUUID(), "USER")).isEmpty());
    }

    @Test
    void wrongPasswordUnknownAndInactiveGiveTheSameError() {
        account(true);
        ApiException a = assertThrows(ApiException.class, () -> service.login("cr-01@chifaa.test", "mauvais"));
        ApiException b = assertThrows(ApiException.class, () -> service.login("inconnu@chifaa.test", "x"));
        account(false);
        ApiException c = assertThrows(ApiException.class,
                () -> service.login("cr-01@chifaa.test", "MotDePasseDemo1"));
        for (ApiException e : new ApiException[]{a, b, c}) {
            assertEquals(HttpStatus.UNAUTHORIZED, e.status());
            assertEquals("BAD_CREDENTIALS", e.code());
        }
    }

    @Test
    void fiveFailuresLockTheAccountEvenWithTheRightPassword() {
        account(true);
        for (int i = 0; i < StaffAuthService.MAX_FAILURES; i++) {
            assertThrows(ApiException.class, () -> service.login("cr-01@chifaa.test", "mauvais"));
        }
        ApiException e = assertThrows(ApiException.class,
                () -> service.login("cr-01@chifaa.test", "MotDePasseDemo1"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, e.status());
    }

    @Test
    void requireRoleAllowsAdminAndListedRolesOnly() {
        StaffUser admin = new StaffUser("AD-01", "Admin");
        StaffUser safety = new StaffUser("SR-01", "Safety reviewer");
        assertDoesNotThrow(() -> admin.requireRole(StaffUser.CLINICAL_REVIEWER));
        assertDoesNotThrow(() -> safety.requireRole(StaffUser.SAFETY_REVIEWER));
        ApiException e = assertThrows(ApiException.class, () -> safety.requireRole(StaffUser.CLINICAL_REVIEWER));
        assertEquals(HttpStatus.FORBIDDEN, e.status());
    }
}
