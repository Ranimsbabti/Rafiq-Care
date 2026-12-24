package tn.rafiqcare.api.game;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.game.GameDtos.AttemptView;
import tn.rafiqcare.api.game.GameDtos.ModuleView;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class GameRepository {

    public record ModuleRow(String moduleId, String title, String topic) {}

    public record AttemptRow(UUID attemptId, String moduleId, int attemptNumber, Integer preScore,
                             Integer quizScore, String status) {}

    private static final RowMapper<AttemptView> ATTEMPT_VIEW = (rs, i) -> new AttemptView(
            rs.getObject("attempt_id", UUID.class), rs.getString("module_id"), rs.getInt("attempt_number"),
            (Integer) rs.getObject("pre_score"), (Integer) rs.getObject("quiz_score"),
            rs.getString("completion_status"), rs.getObject("completed_at", OffsetDateTime.class));

    private final JdbcTemplate jdbc;

    public GameRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Modules actifs avec le nombre de tentatives et le meilleur score de cette utilisatrice. */
    public List<ModuleView> modulesWithProgress(UUID userPid) {
        return jdbc.query("""
                SELECT m.module_id, m.title, m.topic, count(a.attempt_id) AS attempts, max(a.quiz_score) AS best
                FROM game_modules m
                LEFT JOIN game_attempts a ON a.module_id = m.module_id AND a.user_pid = ?
                WHERE m.active
                GROUP BY m.module_id, m.title, m.topic ORDER BY m.module_id
                """, (rs, i) -> new ModuleView(rs.getString("module_id"), rs.getString("title"),
                rs.getString("topic"), rs.getInt("attempts"), (Integer) rs.getObject("best")), userPid);
    }

    public Optional<ModuleRow> findActiveModule(String moduleId) {
        return jdbc.query("SELECT module_id, title, topic FROM game_modules WHERE module_id = ? AND active",
                (rs, i) -> new ModuleRow(rs.getString(1), rs.getString(2), rs.getString(3)), moduleId)
                .stream().findFirst();
    }

    public UUID createAttempt(UUID userPid, String moduleId) {
        return jdbc.queryForObject("""
                INSERT INTO game_attempts (user_pid, module_id, attempt_number, completion_status)
                VALUES (?, ?, COALESCE((SELECT max(attempt_number) FROM game_attempts
                                        WHERE user_pid = ? AND module_id = ?), 0) + 1, 'Started')
                RETURNING attempt_id
                """, UUID.class, userPid, moduleId, userPid, moduleId);
    }

    /** La tentative n'est trouvée que si elle appartient à cette utilisatrice. */
    public Optional<AttemptRow> findAttempt(UUID attemptId, UUID userPid) {
        return jdbc.query("""
                SELECT attempt_id, module_id, attempt_number, pre_score, quiz_score, completion_status
                FROM game_attempts WHERE attempt_id = ? AND user_pid = ?
                """, (rs, i) -> new AttemptRow(rs.getObject(1, UUID.class), rs.getString(2), rs.getInt(3),
                (Integer) rs.getObject(4), (Integer) rs.getObject(5), rs.getString(6)),
                attemptId, userPid).stream().findFirst();
    }

    public int setPreScore(UUID attemptId, int score) {
        return jdbc.update("UPDATE game_attempts SET pre_score = ? WHERE attempt_id = ? "
                + "AND pre_score IS NULL AND completion_status = 'Started'", score, attemptId);
    }

    public int complete(UUID attemptId, int score) {
        return jdbc.update("""
                UPDATE game_attempts SET quiz_score = ?, completion_status = 'Completed', completed_at = now()
                WHERE attempt_id = ? AND completion_status = 'Started' AND pre_score IS NOT NULL
                """, score, attemptId);
    }

    public List<AttemptView> attemptsOf(UUID userPid) {
        return jdbc.query("""
                SELECT attempt_id, module_id, attempt_number, pre_score, quiz_score, completion_status, completed_at
                FROM game_attempts WHERE user_pid = ? ORDER BY module_id, attempt_number
                """, ATTEMPT_VIEW, userPid);
    }
}
