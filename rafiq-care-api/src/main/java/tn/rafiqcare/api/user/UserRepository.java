package tn.rafiqcare.api.user;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Accès SQL à la table users. Les "?" sont des paramètres : jamais de concaténation (anti injection SQL). */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbc;

    public UserRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Crée la ligne et retourne le user_pid généré par PostgreSQL (UUID aléatoire). */
    public UUID insert(String ageBand, String governorate, String preferredLanguage) {
        return jdbc.queryForObject("""
                INSERT INTO users (age_band, governorate, preferred_language, access_channel, age_confirmed_18plus)
                VALUES (?, ?, ?, 'App', TRUE)
                RETURNING user_pid
                """, UUID.class, ageBand, governorate, preferredLanguage);
    }

    public Optional<UserProfile> findProfile(UUID userPid) {
        return jdbc.query("""
                SELECT user_pid, age_band, governorate, preferred_language, registration_date, last_active_date
                FROM users WHERE user_pid = ?
                """, (rs, i) -> new UserProfile(
                rs.getObject("user_pid", UUID.class),
                rs.getString("age_band"),
                rs.getString("governorate").trim(),
                rs.getString("preferred_language"),
                rs.getObject("registration_date", LocalDate.class),
                rs.getObject("last_active_date", LocalDate.class)), userPid).stream().findFirst();
    }

    /** M2 : retourne le nombre de lignes modifiées (0 si le compte n'existe plus). */
    public int updateProfile(UUID userPid, String ageBand, String governorate, String preferredLanguage) {
        return jdbc.update("""
                UPDATE users SET age_band = ?, governorate = ?, preferred_language = ?
                WHERE user_pid = ?
                """, ageBand, governorate, preferredLanguage, userPid);
    }

    public void touchLastActive(UUID userPid) {
        jdbc.update("UPDATE users SET last_active_date = (now() AT TIME ZONE 'UTC')::date WHERE user_pid = ?", userPid);
    }
}
