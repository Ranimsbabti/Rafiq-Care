package tn.rafiqcare.api.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class StaffRepository {

    public record StaffRow(String staffId, String login, String passwordHash, String role, boolean active) {}

    private final JdbcTemplate jdbc;

    public StaffRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<StaffRow> findByLogin(String login) {
        return jdbc.query("SELECT staff_id, login, password_hash, role, active FROM staff WHERE login = ?",
                (rs, i) -> new StaffRow(rs.getString("staff_id"), rs.getString("login"),
                        rs.getString("password_hash"), rs.getString("role"), rs.getBoolean("active")),
                login).stream().findFirst();
    }

    /** Rôle d'un membre actif (vide s'il n'existe pas ou est désactivé). */
    public Optional<String> activeRole(String staffId) {
        return jdbc.query("SELECT role FROM staff WHERE staff_id = ? AND active", (rs, i) -> rs.getString(1),
                staffId).stream().findFirst();
    }

    /** Remplace les faux hachés du seed (« $2b$12$xxxx... ») par un vrai haché bcrypt. */
    public int replacePlaceholderHashes(String realHash) {
        return jdbc.update("UPDATE staff SET password_hash = ? WHERE password_hash LIKE '$2b$12$xxxx%'", realHash);
    }
}
