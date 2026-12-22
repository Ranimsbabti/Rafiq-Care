package tn.rafiqcare.api.kb;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lecture des fiches via la vue v_kb_public : seules les fiches « Clinically approved » et non
 * expirées sont visibles. La règle est dans la vue, donc impossible de l'oublier dans le code.
 */
@Repository
public class KbRepository {

    private final JdbcTemplate jdbc;

    public KbRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Fiches d'un sujet dans l'une des langues données (liste fixe côté serveur, jamais saisie par l'utilisateur). */
    public List<KbItemView> findPublic(String topic, List<String> languages) {
        if (languages.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(", ", languages.stream().map(l -> "?").toList());
        List<Object> args = new ArrayList<>();
        args.add(topic);
        args.addAll(languages);
        return jdbc.query("""
                SELECT content_id, title, topic, language, content_text, source_type, source_reference,
                       evidence_level, review_date, is_fictional
                FROM v_kb_public
                WHERE topic = ? AND language IN (%s)
                ORDER BY content_id
                """.formatted(placeholders), (rs, i) -> new KbItemView(
                rs.getString("content_id"),
                rs.getString("title"),
                rs.getString("topic"),
                rs.getString("language"),
                rs.getString("content_text"),
                rs.getString("source_type"),
                rs.getString("source_reference"),
                rs.getString("evidence_level"),
                rs.getObject("review_date", LocalDate.class),
                rs.getBoolean("is_fictional")), args.toArray());
    }
}
