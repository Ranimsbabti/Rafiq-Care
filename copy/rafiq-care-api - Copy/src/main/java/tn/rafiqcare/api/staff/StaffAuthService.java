package tn.rafiqcare.api.staff;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.JwtService;
import tn.rafiqcare.api.staff.StaffAuthDtos.LoginResponse;
import tn.rafiqcare.api.staff.StaffRepository.StaffRow;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * B1 : connexion du personnel. Mot de passe vérifié avec bcrypt ; message d'erreur identique que le
 * compte existe ou non ; 5 échecs de suite bloquent le compte 15 minutes (en mémoire).
 */
@Service
public class StaffAuthService {

    static final int MAX_FAILURES = 5;
    static final long LOCK_MILLIS = 15 * 60 * 1000L;

    private record Failures(int count, long firstAt) {}

    private final StaffRepository staff;
    private final JwtService jwt;
    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final String dummyHash = encoder.encode("dummy-password-for-timing");
    private final Map<String, Failures> failures = new ConcurrentHashMap<>();

    public StaffAuthService(StaffRepository staff, JwtService jwt) {
        this.staff = staff;
        this.jwt = jwt;
    }

    public LoginResponse login(String rawLogin, String password) {
        String login = rawLogin == null ? "" : rawLogin.trim().toLowerCase();
        checkNotLocked(login);
        StaffRow row = staff.findByLogin(login).orElse(null);
        // On exécute toujours un bcrypt, même pour un compte inconnu : même durée de réponse.
        boolean ok = encoder.matches(password, row != null ? row.passwordHash() : dummyHash);
        if (row == null || !row.active() || !ok) {
            recordFailure(login);
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS", "Identifiants incorrects.");
        }
        failures.remove(login);
        return new LoginResponse(jwt.issueStaff(row.staffId(), row.role()), row.staffId(), row.role(),
                jwt.ttlSeconds());
    }

    private void checkNotLocked(String login) {
        Failures f = failures.get(login);
        if (f == null) {
            return;
        }
        if (System.currentTimeMillis() - f.firstAt() > LOCK_MILLIS) {
            failures.remove(login);
        } else if (f.count() >= MAX_FAILURES) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "TOO_MANY_ATTEMPTS",
                    "Trop de tentatives. Réessayez dans quelques minutes.");
        }
    }

    private void recordFailure(String login) {
        failures.merge(login, new Failures(1, System.currentTimeMillis()),
                (old, n) -> new Failures(old.count() + 1, old.firstAt()));
    }
}
