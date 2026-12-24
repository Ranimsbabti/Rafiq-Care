package tn.rafiqcare.api.survey;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.survey.SurveyDtos.SurveyView;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Repository
public class SurveyRepository {

    private final JdbcTemplate jdbc;

    public SurveyRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Dernier consentement « Survey » de l'utilisatrice (le service a déjà vérifié qu'il est actif). */
    public String latestSurveyConsentId(UUID userPid) {
        return jdbc.queryForObject("SELECT consent_id FROM consents WHERE user_pid = ? "
                + "AND consent_purpose = 'Survey' ORDER BY given_at DESC LIMIT 1", String.class, userPid);
    }

    public boolean exists(UUID userPid, String wave) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM survey_responses WHERE user_pid = ? "
                + "AND survey_wave = ?", Integer.class, userPid, wave);
        return n != null && n > 0;
    }

    public UUID insert(UUID userPid, String consentId, String wave, int satisfaction, String comment,
                       List<String> needs, List<String> sources) {
        UUID id = jdbc.queryForObject("""
                INSERT INTO survey_responses (user_pid, consent_id, survey_wave, survey_date,
                                              chifaa_satisfaction, open_comments)
                VALUES (?, ?, ?, (now() AT TIME ZONE 'UTC')::date, ?, ?) RETURNING response_id
                """, UUID.class, userPid, consentId, wave, satisfaction, comment);
        for (String n : needs) {
            jdbc.update("INSERT INTO survey_unmet_needs (response_id, need) VALUES (?, ?)", id, n);
        }
        for (String s : sources) {
            jdbc.update("INSERT INTO survey_support_sources (response_id, source) VALUES (?, ?)", id, s);
        }
        return id;
    }

    public List<SurveyView> findByUser(UUID userPid) {
        return jdbc.query("""
                SELECT r.response_id, r.survey_wave, r.survey_date, r.chifaa_satisfaction, r.open_comments,
                       COALESCE((SELECT string_agg(need, ',' ORDER BY need) FROM survey_unmet_needs
                                 WHERE response_id = r.response_id), '') AS needs,
                       COALESCE((SELECT string_agg(source, ',' ORDER BY source) FROM survey_support_sources
                                 WHERE response_id = r.response_id), '') AS sources
                FROM survey_responses r WHERE r.user_pid = ? ORDER BY r.survey_date DESC, r.survey_wave DESC
                """, (rs, i) -> new SurveyView(rs.getObject("response_id", UUID.class), rs.getString("survey_wave"),
                rs.getObject("survey_date", LocalDate.class), split(rs.getString("needs")),
                split(rs.getString("sources")), (Integer) rs.getObject("chifaa_satisfaction"),
                rs.getString("open_comments")), userPid);
    }

    private static List<String> split(String s) {
        return s == null || s.isEmpty() ? List.of() : Arrays.asList(s.split(","));
    }
}
