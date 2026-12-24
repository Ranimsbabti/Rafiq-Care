package tn.rafiqcare.api.staff;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffKbDtos.*;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * B2 : cycle de vie d'une fiche : Draft → Clinically approved → Retired.
 * Qui peut quoi : le Content team écrit, le Clinical reviewer approuve ou retire, l'Admin fait tout.
 * Une fiche approuvée n'est jamais modifiée en place : la modifier crée un NOUVEAU brouillon (version +1),
 * et l'ancienne version est retirée seulement quand le nouveau brouillon est approuvé.
 */
@Service
public class StaffKbService {

    private static final Pattern CONTENT_ID = Pattern.compile("^KB-[0-9]{4}$");
    private static final Pattern VERSION = Pattern.compile("^v([0-9]+)\\.([0-9]+)$");
    private static final Set<String> STATUSES = Set.of("Draft", "Clinically approved", "Retired");

    private final StaffKbRepository repo;
    private final Clock clock;

    @Autowired   // deux constructeurs : on indique à Spring lequel utiliser
    public StaffKbService(StaffKbRepository repo) {
        this(repo, Clock.systemUTC());
    }

    StaffKbService(StaffKbRepository repo, Clock clock) {
        this.repo = repo;
        this.clock = clock;
    }

    public List<StaffKbView> list(StaffUser staff, String status) {
        staff.requireRole(StaffUser.CONTENT_TEAM, StaffUser.CLINICAL_REVIEWER);
        String s = status == null || status.isBlank() ? null : status.trim();
        if (s != null && !STATUSES.contains(s)) {
            throw bad("INVALID_STATUS", "Statut invalide (Draft, Clinically approved ou Retired).");
        }
        return repo.list(s);
    }

    public StaffKbView get(StaffUser staff, String contentId) {
        staff.requireRole(StaffUser.CONTENT_TEAM, StaffUser.CLINICAL_REVIEWER);
        return load(contentId);
    }

    @Transactional
    public StaffKbView create(StaffUser staff, KbDraftRequest request) {
        staff.requireRole(StaffUser.CONTENT_TEAM);
        return load(repo.insertDraft(request, "v1.0"));
    }

    @Transactional
    public StaffKbView update(StaffUser staff, String contentId, KbDraftRequest request) {
        staff.requireRole(StaffUser.CONTENT_TEAM);
        StaffKbView item = load(contentId);
        switch (item.status()) {
            case "Draft" -> {
                if (repo.updateDraft(contentId, request) == 0) {
                    throw conflict("INVALID_STATE", "La fiche n'est plus un brouillon.");
                }
                return load(contentId);
            }
            case "Clinically approved" -> {
                String newId = repo.insertDraft(request, nextVersion(item.version()));
                repo.markSuperseded(contentId, newId);
                return load(newId);
            }
            default -> throw conflict("RETIRED_ITEM", "Une fiche retirée ne peut plus être modifiée.");
        }
    }

    @Transactional
    public StaffKbView approve(StaffUser staff, String contentId, ApproveRequest request) {
        staff.requireRole(StaffUser.CLINICAL_REVIEWER);
        StaffKbView item = load(contentId);
        if (!"Draft".equals(item.status())) {
            throw conflict("INVALID_STATE", "Seul un brouillon peut être approuvé.");
        }
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate expiry = request != null && request.expiryDate() != null
                ? request.expiryDate() : today.plusMonths(12);
        if (!expiry.isAfter(today)) {
            throw bad("INVALID_EXPIRY", "La date d'expiration doit être dans le futur.");
        }
        if (repo.approve(contentId, staff.staffId(), today, expiry) == 0) {
            throw conflict("INVALID_STATE", "Seul un brouillon peut être approuvé.");
        }
        repo.retireSupersededBy(contentId);
        return load(contentId);
    }

    @Transactional
    public StaffKbView retire(StaffUser staff, String contentId) {
        staff.requireRole(StaffUser.CLINICAL_REVIEWER);
        load(contentId);
        if (repo.retire(contentId) == 0) {
            throw conflict("INVALID_STATE", "La fiche est déjà retirée.");
        }
        return load(contentId);
    }

    /** v1.0 → v1.1, v2.3 → v2.4. */
    static String nextVersion(String version) {
        Matcher m = VERSION.matcher(version == null ? "" : version);
        if (!m.matches()) {
            return "v1.1";
        }
        return "v" + m.group(1) + "." + (Integer.parseInt(m.group(2)) + 1);
    }

    private StaffKbView load(String contentId) {
        if (contentId == null || !CONTENT_ID.matcher(contentId).matches()) {
            throw notFound();
        }
        return repo.find(contentId).orElseThrow(StaffKbService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "KB_NOT_FOUND", "Fiche introuvable.");
    }

    private static ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    private static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
