package tn.rafiqcare.api.staff;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * B7 : indicateurs agrégés, sans aucune donnée individuelle. Règle du sujet : aucun chiffre n'est
 * affiché pour un groupe de moins de 5 personnes. Un chiffre trop petit est remplacé par
 * {@code hidden = true} (et la valeur reste vide) : le serveur ne l'envoie jamais.
 */
@Service
public class DashboardService {

    /** Taille minimale d'un groupe pour afficher un chiffre. */
    public static final int MIN_GROUP = 5;

    public record Bucket(String label, Long count, boolean hidden) {}

    public record Average(Double value, long n, boolean hidden) {}

    public record Dashboard(Bucket activeUsersLast30Days, Bucket registeredUsers, List<Bucket> topTopics,
                            Average averageMessageRating, Average averageSurveySatisfaction,
                            List<Bucket> safetyEventsByStatus, int minGroupSize) {}

    private final JdbcTemplate jdbc;

    public DashboardService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Disponible pour tout membre connecté de l'équipe : les chiffres sont déjà anonymes. */
    public Dashboard build() {
        Bucket active = bucket("Active users (30 days)", count(
                "SELECT count(*) FROM users WHERE last_active_date >= (now() AT TIME ZONE 'UTC')::date - 30"));
        Bucket registered = bucket("Registered users", count("SELECT count(*) FROM users"));

        List<Bucket> topics = jdbc.query("""
                SELECT topic_tag, count(*) AS n FROM messages
                WHERE sender_role = 'AI' AND topic_tag IS NOT NULL
                GROUP BY topic_tag ORDER BY n DESC, topic_tag LIMIT 10
                """, (rs, i) -> bucket(rs.getString("topic_tag"), rs.getLong("n")));

        Average rating = average("SELECT avg(user_feedback)::float8, count(user_feedback) FROM messages "
                + "WHERE user_feedback IS NOT NULL");
        Average survey = average("SELECT avg(chifaa_satisfaction)::float8, count(chifaa_satisfaction) "
                + "FROM survey_responses WHERE chifaa_satisfaction IS NOT NULL");

        List<Bucket> safety = jdbc.query("""
                SELECT event_status, count(*) AS n FROM safety_events
                GROUP BY event_status
                ORDER BY CASE event_status WHEN 'Open' THEN 1 WHEN 'In progress' THEN 2 WHEN 'Resolved' THEN 3 ELSE 4 END
                """, (rs, i) -> bucket(rs.getString("event_status"), rs.getLong("n")));

        return new Dashboard(active, registered, topics, rating, survey, safety, MIN_GROUP);
    }

    static Bucket bucket(String label, long n) {
        return n < MIN_GROUP ? new Bucket(label, null, true) : new Bucket(label, n, false);
    }

    static Average average(double value, long n) {
        return n < MIN_GROUP ? new Average(null, n, true) : new Average(Math.round(value * 100) / 100.0, n, false);
    }

    private long count(String sql) {
        Long n = jdbc.queryForObject(sql, Long.class);
        return n == null ? 0 : n;
    }

    private Average average(String sql) {
        return jdbc.queryForObject(sql, (rs, i) -> {
            long n = rs.getLong(2);
            return n == 0 ? new Average(null, 0, true) : average(rs.getDouble(1), n);
        });
    }
}
