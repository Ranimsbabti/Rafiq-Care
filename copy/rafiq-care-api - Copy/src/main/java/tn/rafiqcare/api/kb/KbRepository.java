package tn.rafiqcare.api.kb;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lecture des fiches via la vue v_kb_public : seules les fiches « Clinically approved » et non
 * expirées sont visibles. La règle est dans la vue, donc impossible de l'oublier dans le code.
 */
@Repository
public class KbRepository {

    private static final RowMapper<KbItemView> ITEM = (rs, i) -> new KbItemView(
            rs.getString("content_id"),
            rs.getString("title"),
            rs.getString("topic"),
            rs.getString("language"),
            rs.getString("content_text"),
            rs.getString("source_type"),
            rs.getString("source_reference"),
            rs.getString("evidence_level"),
            rs.getObject("review_date", LocalDate.class),
            rs.getBoolean("is_fictional"));

    private static final String ITEM_COLUMNS = """
            content_id, title, topic, language, content_text, source_type, source_reference,
            evidence_level, review_date, is_fictional""";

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
        return jdbc.query("SELECT " + ITEM_COLUMNS + """

                FROM v_kb_public
                WHERE topic = ? AND language IN (%s)
                ORDER BY content_id
                """.formatted(placeholders), ITEM, args.toArray());
    }

    /** M4 : liste filtrée. Chaque filtre est facultatif ; les valeurs sont toujours des paramètres (jamais concaténées). */
    /** Toutes les fiches publiques dans ces langues (le classement par mots-clés se fait côté Java). */
    public List<KbItemView> findAllPublic(List<String> languages) {
        if (languages.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(", ", languages.stream().map(l -> "?").toList());
        return jdbc.query("SELECT " + ITEM_COLUMNS + " FROM v_kb_public WHERE language IN (" + placeholders
                + ") ORDER BY content_id LIMIT 500", ITEM, languages.toArray());
    }

    public List<KbSummary> search(String topic, String language, String keyword) {
        StringBuilder sql = new StringBuilder(
                "SELECT content_id, title, topic, language, evidence_level, review_date FROM v_kb_public WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (topic != null) {
            sql.append(" AND topic = ?");
            args.add(topic);
        }
        if (language != null) {
            sql.append(" AND language = ?");
            args.add(language);
        }
        if (keyword != null) {
            // ESCAPE : un "%" ou "_" tapé par l'utilisatrice est cherché tel quel, pas comme joker.
            sql.append(" AND (title ILIKE ? ESCAPE '\\' OR content_text ILIKE ? ESCAPE '\\')");
            String like = "%" + escapeLike(keyword) + "%";
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY topic, content_id LIMIT 200");
        return jdbc.query(sql.toString(), (rs, i) -> new KbSummary(
                rs.getString("content_id"),
                rs.getString("title"),
                rs.getString("topic"),
                rs.getString("language"),
                rs.getString("evidence_level"),
                rs.getObject("review_date", LocalDate.class)), args.toArray());
    }

    public Optional<KbItemView> findById(String contentId) {
        return jdbc.query("SELECT " + ITEM_COLUMNS + " FROM v_kb_public WHERE content_id = ?", ITEM, contentId)
                .stream().findFirst();
    }

    public List<String> topics() {
        return jdbc.queryForList("SELECT DISTINCT topic FROM v_kb_public ORDER BY topic", String.class);
    }

    static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
