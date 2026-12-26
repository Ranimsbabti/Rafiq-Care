package tn.rafiqcare.api.consent;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class ConsentRepository {

    private final JdbcTemplate jdbc;

    public ConsentRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Enregistre un accord : finalité, version du texte, date (UTC) et mode de recueil. */
    public void insertGiven(UUID userPid, String purpose, String version) {
        jdbc.update("""
                INSERT INTO consents (user_pid, consent_purpose, consent_version, consent_status, given_at, capture_method)
                VALUES (?, ?, ?, 'Given', now(), 'In-app')
                """, userPid, purpose, version);
    }

    /**
     * Retrait : on ne supprime rien, on change le statut en "Withdrawn" avec la date du retrait
     * (la preuve du consentement reste). Retourne le nombre de lignes modifiées.
     */
    public int withdrawActive(UUID userPid, String purpose) {
        return jdbc.update("""
                UPDATE consents SET consent_status = 'Withdrawn', withdrawn_at = now()
                WHERE user_pid = ? AND consent_purpose = ? AND consent_status = 'Given'
                """, userPid, purpose);
    }

    public List<ConsentView> findByUser(UUID userPid) {
        return jdbc.query("""
                SELECT consent_id, consent_purpose, consent_version, consent_status, given_at, withdrawn_at
                FROM consents WHERE user_pid = ? ORDER BY given_at, consent_id
                """, (rs, i) -> new ConsentView(
                rs.getString("consent_id"),
                rs.getString("consent_purpose"),
                rs.getString("consent_version"),
                rs.getString("consent_status"),
                rs.getObject("given_at", OffsetDateTime.class),
                rs.getObject("withdrawn_at", OffsetDateTime.class)), userPid);
    }

    /** Utilise la fonction SQL has_active_consent de ton schéma : la règle vit à un seul endroit. */
    public boolean hasActive(UUID userPid, String purpose) {
        Boolean ok = jdbc.queryForObject("SELECT has_active_consent(?, ?)", Boolean.class, userPid, purpose);
        return Boolean.TRUE.equals(ok);
    }
}
