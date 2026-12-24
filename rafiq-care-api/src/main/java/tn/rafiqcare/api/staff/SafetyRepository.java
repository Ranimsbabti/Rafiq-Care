package tn.rafiqcare.api.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.staff.SafetyDtos.SafetyEventView;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** B3 : lecture via la vue v_safety_queue (délai de résolution calculé par la base). */
@Repository
public class SafetyRepository {

    private static final String SELECT = """
            SELECT event_id, session_id, reviewer_id, org_id, trigger_type, severity, action_taken,
                   event_status, flagged_at, resolved_at, referral_outcome,
                   EXTRACT(EPOCH FROM resolution_delay)::bigint AS delay_s
            FROM v_safety_queue
            """;
    private static final String ORDER = """
            ORDER BY CASE severity WHEN 'Critical' THEN 1 WHEN 'High' THEN 2 WHEN 'Medium' THEN 3 ELSE 4 END,
                     flagged_at
            """;

    private static final RowMapper<SafetyEventView> MAPPER = (rs, i) -> new SafetyEventView(
            rs.getString("event_id"), rs.getString("session_id"), rs.getString("reviewer_id"),
            rs.getString("org_id"), rs.getString("trigger_type"), rs.getString("severity"),
            rs.getString("action_taken"), rs.getString("event_status"),
            rs.getObject("flagged_at", OffsetDateTime.class), rs.getObject("resolved_at", OffsetDateTime.class),
            rs.getString("referral_outcome"), (Long) rs.getObject("delay_s"));

    private final JdbcTemplate jdbc;

    public SafetyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<SafetyEventView> list(String status) {
        StringBuilder sql = new StringBuilder(SELECT);
        List<Object> args = new ArrayList<>();
        if (status != null) {
            sql.append(" WHERE event_status = ?");
            args.add(status);
        }
        sql.append(" ").append(ORDER).append(" LIMIT 200");
        return jdbc.query(sql.toString(), MAPPER, args.toArray());
    }

    public Optional<SafetyEventView> find(UUID eventId) {
        return jdbc.query(SELECT + " WHERE event_id = ?", MAPPER, eventId).stream().findFirst();
    }

    public int assign(UUID eventId, String reviewerId) {
        return jdbc.update("""
                UPDATE safety_events SET reviewer_id = ?,
                       event_status = CASE WHEN event_status = 'Open' THEN 'In progress' ELSE event_status END
                WHERE event_id = ? AND event_status IN ('Open', 'In progress')
                """, reviewerId, eventId);
    }

    /** Les champs null ne changent pas ; resolved_at est posé par la base quand l'événement est résolu. */
    public int updateStatus(UUID eventId, String status, String action, String orgId, String referral) {
        return jdbc.update("""
                UPDATE safety_events SET event_status = ?,
                       action_taken = COALESCE(?, action_taken),
                       org_id = COALESCE(?, org_id),
                       referral_outcome = COALESCE(?, referral_outcome),
                       resolved_at = CASE WHEN ? = 'Resolved' THEN now() ELSE resolved_at END
                WHERE event_id = ?
                """, status, action, orgId, referral, status, eventId);
    }
}
