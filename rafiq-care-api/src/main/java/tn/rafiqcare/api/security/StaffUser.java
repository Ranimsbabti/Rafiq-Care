package tn.rafiqcare.api.security;

import org.springframework.http.HttpStatus;
import tn.rafiqcare.api.error.ApiException;

import java.util.Arrays;

/**
 * Identité d'un membre de l'équipe (back-office), extraite du jeton. Les rôles correspondent à
 * staff.role : Data steward, Clinical reviewer, Safety reviewer, Content team, Admin.
 */
public record StaffUser(String staffId, String role) {

    public static final String ADMIN = "Admin";
    public static final String DATA_STEWARD = "Data steward";
    public static final String CLINICAL_REVIEWER = "Clinical reviewer";
    public static final String SAFETY_REVIEWER = "Safety reviewer";
    public static final String CONTENT_TEAM = "Content team";

    /** Refuse (403) si le rôle n'est pas dans la liste. L'administrateur passe toujours. */
    public void requireRole(String... allowed) {
        if (ADMIN.equals(role) || Arrays.asList(allowed).contains(role)) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ROLE", "Votre rôle ne permet pas cette action.");
    }

    public boolean isAdmin() {
        return ADMIN.equals(role);
    }
}
