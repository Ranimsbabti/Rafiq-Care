package tn.rafiqcare.api.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.staff.StaffRequestDtos.DataRequestStaffView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class StaffRequestRepository {

    private static final String SELECT = """
            SELECT request_id, record_type, user_pid, handled_by, received_at, closed_at, outcome, inpdp_notified,
                   (COALESCE(closed_at, (now() AT TIME ZONE 'UTC')::date) - received_at) AS age_days
            FROM data_requests
            """;

    private static final RowMapper<DataRequestStaffView> MAPPER = (rs, i) -> {
        LocalDate closed = rs.getObject("closed_at", LocalDate.class);
        return new DataRequestStaffView(rs.getString("request_id"), rs.getString("record_type"),
                rs.getString("user_pid"), rs.getString("handled_by"),
                rs.getObject("received_at", LocalDate.class), closed, rs.getString("outcome"),
                rs.getBoolean("inpdp_notified"), closed == null ? "Open" : "Closed", rs.getInt("age_days"));
    };

    private final JdbcTemplate jdbc;

    public StaffRequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<DataRequestStaffView> list(String status, String type) {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if ("Open".equals(status)) {
            sql.append(" AND closed_at IS NULL");
        } else if ("Closed".equals(status)) {
            sql.append(" AND closed_at IS NOT NULL");
        }
        if (type != null) {
            sql.append(" AND record_type = ?");
            args.add(type);
        }
        sql.append(" ORDER BY (closed_at IS NOT NULL), received_at, request_id LIMIT 200");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public Optional<DataRequestStaffView> find(String requestId) {
        return jdbc.query(SELECT + " WHERE request_id = ?", MAPPER, requestId).stream().findFirst();
    }

    public int assign(String requestId, String staffId) {
        return jdbc.update("UPDATE data_requests SET handled_by = ? WHERE request_id = ? AND closed_at IS NULL",
                staffId, requestId);
    }

    /**
     * Supprime le profil. Les clés étrangères font le reste : identité, santé, conversations, jeu et
     * enquêtes partent en cascade ; consentements, demandes et événements de sécurité restent comme
     * preuve, avec user_pid vidé.
     */
    public int deleteUser(UUID userPid) {
        return jdbc.update("DELETE FROM users WHERE user_pid = ?", userPid);
    }

    public int close(String requestId, String staffId, String outcome, Boolean inpdpNotified) {
        return jdbc.update("""
                UPDATE data_requests SET closed_at = (now() AT TIME ZONE 'UTC')::date, outcome = ?,
                       inpdp_notified = COALESCE(?, inpdp_notified), handled_by = COALESCE(handled_by, ?)
                WHERE request_id = ? AND closed_at IS NULL
                """, outcome, inpdpNotified, staffId, requestId);
    }
}
