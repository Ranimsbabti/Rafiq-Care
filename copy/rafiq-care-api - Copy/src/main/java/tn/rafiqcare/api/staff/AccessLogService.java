package tn.rafiqcare.api.staff;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.StaffUser;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * B6 : journal d'accès. Chaque consultation ou modification de données sensibles par le personnel
 * est écrite automatiquement (qui, quoi, quand, pourquoi). La table est en ajout seul (déclencheur SQL).
 */
@Service
public class AccessLogService {

    public static final Set<String> PURPOSES =
            Set.of("Safety follow-up", "Support", "Analysis", "Maintenance", "Audit", "Other");
    private static final Set<String> ACTIONS = Set.of("Read", "Export", "Edit", "Delete");

    public record LogEntry(String logId, String staffId, String tableName, String recordRef, String action,
                           String purpose, OffsetDateTime accessedAt) {}

    private final JdbcTemplate jdbc;

    public AccessLogService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Écrit une ligne dans le journal. À appeler dans la même transaction que l'accès lui-même. */
    public void record(StaffUser staff, String table, String ref, String action, String purpose) {
        String safeRef = ref == null ? "-" : (ref.length() > 50 ? ref.substring(0, 50) : ref);
        jdbc.update("INSERT INTO access_log (staff_id, table_name, record_ref, action, purpose) "
                + "VALUES (?, ?, ?, ?, ?)", staff.staffId(), table, safeRef, action, purpose);
    }

    /** Lecture du journal (Data steward / Admin). Consulter le journal est lui-même journalisé. */
    public List<LogEntry> list(StaffUser staff, String staffId, String table, String action, LocalDate from,
                               LocalDate to, Integer limit) {
        staff.requireRole(StaffUser.DATA_STEWARD);
        if (action != null && !ACTIONS.contains(action)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ACTION", "Action invalide (Read, Export, Edit, Delete).");
        }
        int max = limit == null ? 100 : Math.max(1, Math.min(limit, 500));
        StringBuilder sql = new StringBuilder("SELECT log_id, staff_id, table_name, record_ref, action, purpose, "
                + "accessed_at FROM access_log WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (staffId != null && !staffId.isBlank()) {
            sql.append(" AND staff_id = ?");
            args.add(staffId.trim());
        }
        if (table != null && !table.isBlank()) {
            sql.append(" AND table_name = ?");
            args.add(table.trim());
        }
        if (action != null) {
            sql.append(" AND action = ?");
            args.add(action);
        }
        if (from != null) {
            sql.append(" AND accessed_at >= ?");
            args.add(from.atStartOfDay().atOffset(ZoneOffset.UTC));
        }
        if (to != null) {
            sql.append(" AND accessed_at < ?");
            args.add(to.plusDays(1).atStartOfDay().atOffset(ZoneOffset.UTC));
        }
        sql.append(" ORDER BY accessed_at DESC LIMIT ").append(max);
        List<LogEntry> rows = jdbc.query(sql.toString(), (rs, i) -> new LogEntry(
                rs.getString("log_id"), rs.getString("staff_id"), rs.getString("table_name"),
                rs.getString("record_ref"), rs.getString("action"), rs.getString("purpose"),
                rs.getObject("accessed_at", OffsetDateTime.class)), args.toArray());
        record(staff, "access_log", "list", "Read", "Audit");
        return rows;
    }
}
