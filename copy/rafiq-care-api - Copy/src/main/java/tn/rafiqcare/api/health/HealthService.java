package tn.rafiqcare.api.health;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.config.AppProperties;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.health.HealthDtos.*;
import tn.rafiqcare.api.kb.KbRepository;
import tn.rafiqcare.api.user.UserRepository;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * Module M3. RÈGLE CENTRALE du projet : aucune lecture ni écriture de health_profiles ou
 * health_checkins sans consentement santé "Given". Chaque méthode publique commence donc par
 * requireHealthConsent(). Les contrôleurs n'ont pas d'autre accès aux données de santé.
 */
@Service
public class HealthService {

    static final String PREFER_NOT_TO_SAY = "Prefer not to say";
    /** Sujet de la bibliothèque associé à la fertilité (taxonomie provisoire, question Q-08). */
    static final String FERTILITY_TOPIC = "Fertilité";

    private final HealthRepository repo;
    private final ConsentService consents;
    private final KbRepository kb;
    private final UserRepository users;
    private final AppProperties props;

    public HealthService(HealthRepository repo, ConsentService consents, KbRepository kb,
                         UserRepository users, AppProperties props) {
        this.repo = repo;
        this.consents = consents;
        this.kb = kb;
        this.users = users;
        this.props = props;
    }

    private void requireHealthConsent(UUID userPid) {
        consents.requireActive(userPid, ConsentService.HEALTH_DATA);
    }

    private static LocalDate todayUtc() {
        return LocalDate.now(ZoneOffset.UTC);
    }

    // ------------------------------------------------------------------ Mon parcours

    public HealthProfileResponse getProfile(UUID userPid) {
        requireHealthConsent(userPid);
        return repo.findProfile(userPid).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "HEALTH_PROFILE_NOT_FOUND",
                        "Le parcours de santé n'a pas encore été renseigné."));
    }

    @Transactional
    public HealthProfileResponse saveProfile(UUID userPid, HealthProfileRequest r) {
        requireHealthConsent(userPid);

        int currentYear = todayUtc().getYear();
        // Règle laissée à l'API par le schéma : l'année du diagnostic ne peut pas être dans le futur.
        if (r.diagnosisYear() != null && r.diagnosisYear() > currentYear) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_DIAGNOSIS_YEAR",
                    "L'année du diagnostic ne peut pas être dans le futur.");
        }
        // Si l'année est connue, l'ancienneté en est déduite : les deux champs restent cohérents.
        String band = r.diagnosisYear() != null ? bandFor(currentYear - r.diagnosisYear()) : r.diagnosisPeriodBand();

        List<String> treatments = r.treatments() == null ? List.of()
                : List.copyOf(new LinkedHashSet<>(r.treatments()));
        if (treatments.contains(PREFER_NOT_TO_SAY) && treatments.size() > 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TREATMENTS",
                    "« Je préfère ne pas répondre » ne peut pas être combiné avec d'autres traitements.");
        }

        repo.upsertProfile(userPid, new HealthRepository.ProfileRow(r.cancerType(), r.carePhase(), band,
                r.diagnosisYear(), r.facilityType(), r.fertilityInfoInterest(), props.consent().currentVersion()));
        repo.replaceTreatments(userPid, treatments);
        return repo.findProfile(userPid).orElseThrow();
    }

    /** Même découpage que la colonne diagnosis_period_band : <1 an, 1-2 ans, 3-5 ans, >5 ans. */
    static String bandFor(int yearsSinceDiagnosis) {
        if (yearsSinceDiagnosis <= 0) return "<1 yr";
        if (yearsSinceDiagnosis <= 2) return "1-2 yrs";
        if (yearsSinceDiagnosis <= 5) return "3-5 yrs";
        return ">5 yrs";
    }

    // ------------------------------------------------------------------ Bilans

    @Transactional
    public CheckinResponse addCheckin(UUID userPid, CheckinRequest r) {
        requireHealthConsent(userPid);
        if (r.date().isAfter(todayUtc())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CHECKIN_DATE",
                    "La date du bilan ne peut pas être dans le futur.");
        }
        List<String> effects = r.sideEffects() == null ? List.of()
                : List.copyOf(new LinkedHashSet<>(r.sideEffects()));
        UUID id = repo.insertCheckin(userPid, r.date());
        repo.insertSideEffects(id, effects);
        return new CheckinResponse(id, r.date(), effects);
    }

    public List<CheckinResponse> listCheckins(UUID userPid) {
        requireHealthConsent(userPid);
        return repo.findCheckins(userPid);
    }

    // ------------------------------------------------------------------ Export (M7)

    /** Données de santé exportées. */
    public record HealthExport(HealthProfileResponse profile, List<CheckinResponse> checkins) {}

    /**
     * Pour l'export « Mes données » : les données de santé ne sont incluses que si le consentement
     * santé est actif (même règle que partout). Retourne null sinon, sans lever d'erreur.
     */
    public HealthExport exportForUser(UUID userPid) {
        if (!consents.hasActive(userPid, ConsentService.HEALTH_DATA)) {
            return null;
        }
        return new HealthExport(repo.findProfile(userPid).orElse(null), repo.findCheckins(userPid));
    }

    // ------------------------------------------------------------------ Fertilité

    /** Si l'utilisatrice a demandé des informations sur la fertilité, on propose les fiches du sujet. */
    public FertilityResponse fertilityContent(UUID userPid) {
        requireHealthConsent(userPid);
        boolean interested = repo.findProfile(userPid)
                .map(p -> Boolean.TRUE.equals(p.fertilityInfoInterest())).orElse(false);
        if (!interested) {
            return new FertilityResponse(false, List.of());
        }
        String preferred = users.findProfile(userPid).map(u -> u.preferredLanguage()).orElse("French");
        return new FertilityResponse(true, kb.findPublic(FERTILITY_TOPIC, languagesFor(preferred)));
    }

    /**
     * Langues des fiches à proposer, par ordre de préférence. Les valeurs sont les mêmes pour la
     * préférence de l'utilisatrice et pour les fiches : Arabic / French / English. On propose d'abord
     * sa langue, puis le français en repli (la langue la plus couverte).
     */
    public static List<String> languagesFor(String preferredLanguage) {
        return switch (preferredLanguage) {
            case "Arabic" -> List.of("Arabic", "French");
            case "English" -> List.of("English", "French");
            default -> List.of("French");
        };
    }
}
