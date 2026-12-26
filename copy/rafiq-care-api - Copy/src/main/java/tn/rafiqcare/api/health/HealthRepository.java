package tn.rafiqcare.api.health;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import tn.rafiqcare.api.health.HealthDtos.CheckinResponse;
import tn.rafiqcare.api.health.HealthDtos.HealthProfileResponse;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Accès SQL à health_profiles, health_profile_treatments, health_checkins et checkin_side_effects.
 * Ce dépôt ne vérifie PAS le consentement : c'est le rôle de HealthService, seul point d'entrée.
 */
@Repository
public class HealthRepository {

    /** Valeurs déjà validées, prêtes à être écrites. */
    public record ProfileRow(String cancerType, String carePhase, String diagnosisPeriodBand, Integer diagnosisYear,
                             String facilityType, Boolean fertilityInfoInterest, String consentVersion) {}

    private final JdbcTemplate jdbc;

    public HealthRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Une seule fiche santé par utilisatrice : crée ou remplace (clé primaire = user_pid). */
    public void upsertProfile(UUID userPid, ProfileRow p) {
        jdbc.update("""
                INSERT INTO health_profiles (user_pid, cancer_type, care_phase, diagnosis_period_band, diagnosis_year,
                                             facility_type, fertility_info_interest, health_consent_version, updated_at)
                VALUES (?, ?, ?, ?, ?::smallint, ?, ?, ?, now())
                ON CONFLICT (user_pid) DO UPDATE SET
                    cancer_type = EXCLUDED.cancer_type,
                    care_phase = EXCLUDED.care_phase,
                    diagnosis_period_band = EXCLUDED.diagnosis_period_band,
                    diagnosis_year = EXCLUDED.diagnosis_year,
                    facility_type = EXCLUDED.facility_type,
                    fertility_info_interest = EXCLUDED.fertility_info_interest,
                    health_consent_version = EXCLUDED.health_consent_version,
                    updated_at = now()
                """, userPid, p.cancerType(), p.carePhase(), p.diagnosisPeriodBand(), p.diagnosisYear(),
                p.facilityType(), p.fertilityInfoInterest(), p.consentVersion());
    }

    public void replaceTreatments(UUID userPid, List<String> treatments) {
        jdbc.update("DELETE FROM health_profile_treatments WHERE user_pid = ?", userPid);
        if (!treatments.isEmpty()) {
            jdbc.batchUpdate("INSERT INTO health_profile_treatments (user_pid, treatment_type) VALUES (?, ?)",
                    treatments.stream().map(t -> new Object[]{userPid, t}).toList());
        }
    }

    public Optional<HealthProfileResponse> findProfile(UUID userPid) {
        List<String> treatments = jdbc.queryForList(
                "SELECT treatment_type FROM health_profile_treatments WHERE user_pid = ? ORDER BY treatment_type",
                String.class, userPid);
        return jdbc.query("""
                SELECT cancer_type, care_phase, diagnosis_period_band, diagnosis_year, facility_type,
                       fertility_info_interest, updated_at
                FROM health_profiles WHERE user_pid = ?
                """, (rs, i) -> new HealthProfileResponse(
                rs.getString("cancer_type"),
                rs.getString("care_phase"),
                rs.getString("diagnosis_period_band"),
                rs.getObject("diagnosis_year", Integer.class),
                rs.getString("facility_type"),
                rs.getObject("fertility_info_interest", Boolean.class),
                treatments,
                rs.getObject("updated_at", OffsetDateTime.class)), userPid).stream().findFirst();
    }

    public UUID insertCheckin(UUID userPid, LocalDate date) {
        return jdbc.queryForObject("""
                INSERT INTO health_checkins (user_pid, checkin_date) VALUES (?, ?) RETURNING checkin_id
                """, UUID.class, userPid, date);
    }

    public void insertSideEffects(UUID checkinId, List<String> sideEffects) {
        if (!sideEffects.isEmpty()) {
            jdbc.batchUpdate("INSERT INTO checkin_side_effects (checkin_id, side_effect) VALUES (?, ?)",
                    sideEffects.stream().map(s -> new Object[]{checkinId, s}).toList());
        }
    }

    /** Historique, du plus récent au plus ancien. Une seule requête, regroupée ensuite en Java. */
    public List<CheckinResponse> findCheckins(UUID userPid) {
        Map<UUID, LocalDate> dates = new LinkedHashMap<>();
        Map<UUID, List<String>> effects = new LinkedHashMap<>();
        jdbc.query("""
                SELECT c.checkin_id, c.checkin_date, se.side_effect
                FROM health_checkins c
                LEFT JOIN checkin_side_effects se ON se.checkin_id = c.checkin_id
                WHERE c.user_pid = ?
                ORDER BY c.checkin_date DESC, c.checkin_id, se.side_effect
                """, rs -> {
            UUID id = rs.getObject("checkin_id", UUID.class);
            dates.putIfAbsent(id, rs.getObject("checkin_date", LocalDate.class));
            List<String> list = effects.computeIfAbsent(id, k -> new ArrayList<>());
            String se = rs.getString("side_effect");
            if (se != null) {
                list.add(se);
            }
        }, userPid);
        return dates.entrySet().stream()
                .map(e -> new CheckinResponse(e.getKey(), e.getValue(), effects.get(e.getKey())))
                .toList();
    }
}
