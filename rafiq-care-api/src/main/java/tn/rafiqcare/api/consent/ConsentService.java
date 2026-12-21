package tn.rafiqcare.api.consent;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.error.ApiException;

import java.util.UUID;

/**
 * Règle de sécurité du document : aucune lecture des données de santé sans consentement santé
 * au statut "Given". Les modules santé (M3) appelleront requireActive(...) AVANT toute requête.
 */
@Service
public class ConsentService {

    public static final String SERVICE_USE = "Service use";
    public static final String HEALTH_DATA = "Health data";
    public static final String SURVEY = "Survey";

    private final ConsentRepository repo;

    public ConsentService(ConsentRepository repo) {
        this.repo = repo;
    }

    public boolean hasActive(UUID userPid, String purpose) {
        return repo.hasActive(userPid, purpose);
    }

    public void requireActive(UUID userPid, String purpose) {
        if (!repo.hasActive(userPid, purpose)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "CONSENT_REQUIRED",
                    "Le consentement « " + purpose + " » est nécessaire pour accéder à cette ressource.");
        }
    }
}
