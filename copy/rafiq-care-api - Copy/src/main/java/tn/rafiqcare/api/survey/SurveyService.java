package tn.rafiqcare.api.survey;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.survey.SurveyDtos.*;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

/**
 * M9 : enquête de satisfaction. Règle : l'enquête n'existe pour l'utilisatrice que si son consentement
 * « Survey » est actif (vérifié côté serveur, pas seulement masqué dans l'application). Une seule
 * réponse par vague.
 */
@Service
public class SurveyService {

    static final String CURRENT_WAVE = "W1";

    private final SurveyRepository repo;
    private final ConsentService consents;

    public SurveyService(SurveyRepository repo, ConsentService consents) {
        this.repo = repo;
        this.consents = consents;
    }

    public SurveyInfo info(UUID userPid) {
        boolean available = consents.hasActive(userPid, ConsentService.SURVEY);
        boolean answered = available && repo.exists(userPid, CURRENT_WAVE);
        return new SurveyInfo(available, answered, CURRENT_WAVE, SurveyDtos.NEED_OPTIONS,
                SurveyDtos.SOURCE_OPTIONS);
    }

    @Transactional
    public SurveyView submit(UUID userPid, SurveyRequest r) {
        consents.requireActive(userPid, ConsentService.SURVEY);
        if (repo.exists(userPid, CURRENT_WAVE)) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ANSWERED",
                    "Vous avez déjà répondu à cette enquête.");
        }
        String comment = r.comment() == null || r.comment().isBlank() ? null : r.comment().trim();
        UUID id = repo.insert(userPid, repo.latestSurveyConsentId(userPid), CURRENT_WAVE, r.satisfaction(),
                comment, distinct(r.unmetNeeds()), distinct(r.supportSources()));
        return repo.findByUser(userPid).stream().filter(v -> v.responseId().equals(id)).findFirst().orElseThrow();
    }

    public List<SurveyView> mine(UUID userPid) {
        return repo.findByUser(userPid);
    }

    private static List<String> distinct(List<String> l) {
        return l == null ? List.of() : List.copyOf(new LinkedHashSet<>(l));
    }
}
