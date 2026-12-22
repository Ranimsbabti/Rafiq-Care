package tn.rafiqcare.api.organisation;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.error.ApiException;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Module M6 : annuaire de services (lecture seule). */
@Service
public class OrganisationService {

    private static final Pattern GOVERNORATE = Pattern.compile(
            "^TN-(11|12|13|14|21|22|23|31|32|33|34|41|42|43|51|52|53|61|71|72|73|81|82|83)$");
    private static final Set<String> SERVICE_TYPES = Set.of(
            "Oncology", "Psychological", "Legal", "Fertility", "Financial",
            "Peers", "Prosthetics and wigs", "Transport", "CNAM aid");
    private static final Pattern ORG_ID = Pattern.compile("^ORG-[0-9]{3}$");

    private final OrganisationRepository repo;

    public OrganisationService(OrganisationRepository repo) {
        this.repo = repo;
    }

    public List<OrganisationView> search(String governorate, String serviceType) {
        String g = blankToNull(governorate);
        String s = blankToNull(serviceType);
        if (g != null && !GOVERNORATE.matcher(g).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_GOVERNORATE",
                    "Gouvernorat invalide (code ISO TN-XX).");
        }
        if (s != null && !SERVICE_TYPES.contains(s)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SERVICE_TYPE", "Type de service invalide.");
        }
        return repo.search(g, s);
    }

    public OrganisationView get(String orgId) {
        if (orgId == null || !ORG_ID.matcher(orgId).matches()) {
            throw notFound();
        }
        return repo.findById(orgId).orElseThrow(OrganisationService::notFound);
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ORG_NOT_FOUND", "Service introuvable.");
    }
}
