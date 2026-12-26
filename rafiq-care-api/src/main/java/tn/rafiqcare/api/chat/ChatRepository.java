package tn.rafiqcare.api.chat;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.chat.ChatDtos.MessageView;
import tn.rafiqcare.api.chat.ChatDtos.SessionView;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public class ChatRepository {

    private final JdbcTemplate jdbc;

    public ChatRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public UUID createSession(UUID userPid) {
        return jdbc.queryForObject(
                "INSERT INTO chat_sessions (user_pid, channel) VALUES (?, 'App') RETURNING session_id",
                UUID.class, userPid);
    }

    /** Vrai seulement si la session existe ET appartient à cette utilisatrice. */
    public boolean sessionBelongsTo(UUID sessionId, UUID userPid) {
        Integer n = jdbc.queryForObject(
                "SELECT count(*) FROM chat_sessions WHERE session_id = ? AND user_pid = ?",
                Integer.class, sessionId, userPid);
        return n != null && n > 0;
    }

    public List<SessionView> sessionsOf(UUID userPid) {
        return jdbc.query(
                "SELECT session_id, started_at FROM chat_sessions WHERE user_pid = ? "
                        + "ORDER BY started_at DESC LIMIT 50",
                (rs, i) -> new SessionView(rs.getObject("session_id", UUID.class),
                        rs.getObject("started_at", OffsetDateTime.class)),
                userPid);
    }

    public UUID insertUserMessage(UUID sessionId, String text, String language, boolean distress) {
        return jdbc.queryForObject("""
                INSERT INTO messages (session_id, sender_role, message_text, detected_language, distress_flag)
                VALUES (?, 'User', ?, ?, ?) RETURNING message_id
                """, UUID.class, sessionId, text, language, distress);
    }

    public UUID insertAiMessage(UUID sessionId, String text, String language, String contentId,
                                String topicTag, boolean distress, int latencyMs) {
        return jdbc.queryForObject("""
                INSERT INTO messages (session_id, content_id, sender_role, message_text, detected_language,
                                      topic_tag, distress_flag, response_latency_ms)
                VALUES (?, ?, 'AI', ?, ?, ?, ?, ?) RETURNING message_id
                """, UUID.class, sessionId, contentId, text, language, topicTag, distress, latencyMs);
    }

    /**
     * La question et sa réponse sont écrites dans la même transaction, donc now() leur donne la même
     * heure : à heure égale, la question passe en premier.
     */
    public List<MessageView> history(UUID sessionId) {
        return jdbc.query("""
                SELECT message_id, sender_role, message_text, message_timestamp, content_id, distress_flag, user_feedback
                FROM messages WHERE session_id = ?
                ORDER BY message_timestamp, CASE sender_role WHEN 'User' THEN 0 ELSE 1 END, message_id
                """, (rs, i) -> new MessageView(
                rs.getObject("message_id", UUID.class),
                rs.getString("sender_role"),
                rs.getString("message_text"),
                rs.getObject("message_timestamp", OffsetDateTime.class),
                rs.getString("content_id"),
                rs.getBoolean("distress_flag"),
                rs.getObject("user_feedback") == null ? null : rs.getInt("user_feedback")), sessionId);
    }

    /**
     * Note de 1 à 5 sur une réponse du chat. Le filtre sur user_pid et 'AI' garantit qu'on ne note que
     * les réponses de ses propres conversations. Retourne le nombre de lignes modifiées (0 ou 1).
     */
    public int saveFeedback(UUID messageId, UUID userPid, int rating) {
        return jdbc.update("""
                UPDATE messages m SET user_feedback = ?
                FROM chat_sessions s
                WHERE s.session_id = m.session_id AND m.message_id = ? AND s.user_pid = ? AND m.sender_role = 'AI'
                """, rating, messageId, userPid);
    }

    /** Événement de sécurité ouvert (file de revue humaine). */
    public void insertOpenSafetyEvent(UUID userPid, UUID sessionId, String triggerType, String severity,
                                      String action) {
        jdbc.update("""
                INSERT INTO safety_events (user_pid, session_id, trigger_type, severity, action_taken, event_status)
                VALUES (?, ?, ?, ?, ?, 'Open')
                """, userPid, sessionId, triggerType, severity, action);
    }

    /** Limite du chatbot (diagnostic / dosage) : on garde une trace, sans file de revue. */
    public void insertClosedSafetyEvent(UUID userPid, UUID sessionId, String triggerType) {
        jdbc.update("""
                INSERT INTO safety_events (user_pid, session_id, trigger_type, severity, action_taken,
                                           event_status, resolved_at)
                VALUES (?, ?, ?, 'Low', 'None needed', 'Closed', now())
                """, userPid, sessionId, triggerType);
    }
}
