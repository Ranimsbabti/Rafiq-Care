package tn.rafiqcare.api.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.staff.StaffKbDtos.KbDraftRequest;
import tn.rafiqcare.api.staff.StaffKbDtos.StaffKbView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** B2 : accès à kb_items SANS passer par la vue publique (le personnel voit aussi brouillons et retirées). */
@Repository
public class StaffKbRepository {

    private static final String COLUMNS = """
            content_id, title, topic, content_text, language, source_type, source_reference, evidence_level,
            local_applicability, content_version, approval_status, clinical_reviewer, review_date,
            expiry_date, superseded_by, is_fictional
            """;

    private static final RowMapper<StaffKbView> MAPPER = (rs, i) -> new StaffKbView(
            rs.getString("content_id"), rs.getString("title"), rs.getString("topic"),
            rs.getString("content_text"), rs.getString("language"), rs.getString("source_type"),
            rs.getString("source_reference"), rs.getString("evidence_level"),
            rs.getString("local_applicability"), rs.getString("content_version"),
            rs.getString("approval_status"), rs.getString("clinical_reviewer"),
            rs.getObject("review_date", LocalDate.class), rs.getObject("expiry_date", LocalDate.class),
            rs.getString("superseded_by"), rs.getBoolean("is_fictional"));

    private final JdbcTemplate jdbc;

    public StaffKbRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<StaffKbView> list(String status) {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM kb_items");
        List<Object> args = new ArrayList<>();
        if (status != null) {
            sql.append(" WHERE approval_status = ?");
            args.add(status);
        }
        sql.append(" ORDER BY content_id DESC LIMIT 200");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public Optional<StaffKbView> find(String contentId) {
        return jdbc.query("SELECT " + COLUMNS + " FROM kb_items WHERE content_id = ?", MAPPER, contentId)
                .stream().findFirst();
    }

    public String insertDraft(KbDraftRequest r, String version) {
        return jdbc.queryForObject("""
                INSERT INTO kb_items (title, topic, content_text, language, source_type, source_reference,
                                      evidence_level, local_applicability, content_version, approval_status)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'Draft') RETURNING content_id
                """, String.class, r.title().trim(), r.topic().trim(), r.contentText(), r.language(),
                r.sourceType(), r.sourceReference(), r.evidenceLevel(), r.localApplicability(), version);
    }

    /** Modifie un brouillon en place ; 0 ligne si la fiche n'est plus un brouillon. */
    public int updateDraft(String contentId, KbDraftRequest r) {
        return jdbc.update("""
                UPDATE kb_items SET title = ?, topic = ?, content_text = ?, language = ?, source_type = ?,
                       source_reference = ?, evidence_level = ?, local_applicability = ?
                WHERE content_id = ? AND approval_status = 'Draft'
                """, r.title().trim(), r.topic().trim(), r.contentText(), r.language(), r.sourceType(),
                r.sourceReference(), r.evidenceLevel(), r.localApplicability(), contentId);
    }

    /** L'ancienne version pointe vers la nouvelle (colonne superseded_by). */
    public void markSuperseded(String oldId, String newId) {
        jdbc.update("UPDATE kb_items SET superseded_by = ? WHERE content_id = ?", newId, oldId);
    }

    public int approve(String contentId, String reviewerId, LocalDate reviewDate, LocalDate expiryDate) {
        return jdbc.update("""
                UPDATE kb_items SET approval_status = 'Clinically approved', clinical_reviewer = ?,
                       review_date = ?, expiry_date = ?
                WHERE content_id = ? AND approval_status = 'Draft'
                """, reviewerId, reviewDate, expiryDate, contentId);
    }

    /** Quand une nouvelle version est approuvée, l'ancienne (qui pointe vers elle) est retirée. */
    public int retireSupersededBy(String newId) {
        return jdbc.update("""
                UPDATE kb_items SET approval_status = 'Retired'
                WHERE superseded_by = ? AND approval_status = 'Clinically approved'
                """, newId);
    }

    public int retire(String contentId) {
        return jdbc.update("UPDATE kb_items SET approval_status = 'Retired' "
                + "WHERE content_id = ? AND approval_status <> 'Retired'", contentId);
    }
}
