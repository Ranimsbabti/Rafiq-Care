package tn.rafiqcare.api.mydata;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class DataRequestRepository {

    private static final String COLUMNS = "request_id, record_type, received_at, closed_at, outcome";

    private static final RowMapper<DataRequestView> MAPPER = (rs, i) -> {
        LocalDate closed = rs.getObject("closed_at", LocalDate.class);
        return new DataRequestView(
                rs.getString("request_id"),
                rs.getString("record_type"),
                rs.getObject("received_at", LocalDate.class),
                closed,
                rs.getString("outcome"),
                closed == null ? "Open" : "Closed");
    };

    private final JdbcTemplate jdbc;

    public DataRequestRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** La demande de suppression est enregistrée ici ; elle est traitée dans le back-office. */
    public DataRequestView insertDeletion(UUID userPid) {
        return jdbc.queryForObject("""
                INSERT INTO data_requests (user_pid, record_type) VALUES (?, 'Deletion request')
                RETURNING """ + " " + COLUMNS, MAPPER, userPid);
    }

    public Optional<DataRequestView> findOpenDeletion(UUID userPid) {
        return jdbc.query("SELECT " + COLUMNS + """

                FROM data_requests
                WHERE user_pid = ? AND record_type = 'Deletion request' AND closed_at IS NULL
                ORDER BY received_at DESC, request_id DESC LIMIT 1
                """, MAPPER, userPid).stream().findFirst();
    }

    public List<DataRequestView> findByUser(UUID userPid) {
        return jdbc.query("SELECT " + COLUMNS + """

                FROM data_requests WHERE user_pid = ? ORDER BY received_at DESC, request_id DESC
                """, MAPPER, userPid);
    }
}
