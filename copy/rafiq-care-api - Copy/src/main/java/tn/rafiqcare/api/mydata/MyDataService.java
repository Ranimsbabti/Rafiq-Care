package tn.rafiqcare.api.mydata;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.config.AppProperties;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.consent.ConsentService;
import tn.rafiqcare.api.consent.ConsentView;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.game.GameRepository;
import tn.rafiqcare.api.health.HealthService;
import tn.rafiqcare.api.survey.SurveyRepository;
import tn.rafiqcare.api.mydata.MyDataDtos.ExportResponse;
import tn.rafiqcare.api.user.UserProfile;
import tn.rafiqcare.api.user.UserRepository;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Module M7 « Mes données » : voir et retirer ses consentements un par un, exporter ses données,
 * demander la suppression de son compte. Chaque opération ne touche que les données du jeton.
 */
@Service
public class MyDataService {

    /** Finalités que l'utilisatrice peut accorder ou retirer depuis l'application. */
    static final Set<String> OPTIONAL_PURPOSES = Set.of(ConsentService.HEALTH_DATA, ConsentService.SURVEY);

    private final ConsentRepository consentRepo;
    private final ConsentService consents;
    private final UserRepository users;
    private final HealthService health;
    private final DataRequestRepository requests;
    private final GameRepository games;
    private final SurveyRepository surveys;
    private final AppProperties props;

    public MyDataService(ConsentRepository consentRepo, ConsentService consents, UserRepository users,
                         HealthService health, DataRequestRepository requests, GameRepository games,
                         SurveyRepository surveys, AppProperties props) {
        this.consentRepo = consentRepo;
        this.consents = consents;
        this.users = users;
        this.health = health;
        this.requests = requests;
        this.games = games;
        this.surveys = surveys;
        this.props = props;
    }

    /** Accorder (ou ré-accorder) un consentement facultatif, par exemple le consentement santé plus tard. */
    @Transactional
    public List<ConsentView> grant(UUID userPid, String purpose) {
        checkOptional(purpose);
        if (!consents.hasActive(userPid, purpose)) {
            consentRepo.insertGiven(userPid, purpose, props.consent().currentVersion());
        }
        return consentRepo.findByUser(userPid);
    }

    /** Retirer un consentement : le statut passe à Withdrawn avec la date, la preuve est conservée. */
    @Transactional
    public List<ConsentView> withdraw(UUID userPid, String purpose) {
        if (ConsentService.SERVICE_USE.equals(purpose)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "USE_DELETION_REQUEST",
                    "Le consentement « utilisation du service » ne peut pas être retiré seul : "
                            + "faites une demande de suppression de compte.");
        }
        checkOptional(purpose);
        if (consentRepo.withdrawActive(userPid, purpose) == 0) {
            throw new ApiException(HttpStatus.CONFLICT, "CONSENT_NOT_ACTIVE",
                    "Ce consentement n'est pas actif.");
        }
        return consentRepo.findByUser(userPid);
    }

    /** Une demande de suppression ouverte à la fois : un second appel renvoie la demande existante. */
    @Transactional
    public DataRequestView requestDeletion(UUID userPid) {
        return requests.findOpenDeletion(userPid).orElseGet(() -> requests.insertDeletion(userPid));
    }

    public List<DataRequestView> myRequests(UUID userPid) {
        return requests.findByUser(userPid);
    }

    public ExportResponse export(UUID userPid) {
        UserProfile profile = users.findProfile(userPid).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Compte introuvable."));
        return new ExportResponse(OffsetDateTime.now(ZoneOffset.UTC), profile, consentRepo.findByUser(userPid),
                health.exportForUser(userPid), requests.findByUser(userPid),
                games.attemptsOf(userPid), surveys.findByUser(userPid));
    }

    private static void checkOptional(String purpose) {
        if (purpose == null || !OPTIONAL_PURPOSES.contains(purpose)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PURPOSE",
                    "Finalité invalide (Health data ou Survey).");
        }
    }
}
