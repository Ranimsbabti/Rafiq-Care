package tn.rafiqcare.api.staff;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.SafetyDtos.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * B3 : file de sécurité. Statuts : Open → In progress → Resolved → Closed (jamais en arrière).
 * Un Safety reviewer ne traite que les événements qui lui sont attribués ; l'Admin peut tout.
 */
@Service
public class SafetyService {

    private static final String PURPOSE = "Safety follow-up";
    private static final Set<String> STATUSES = Set.of("Open", "In progress", "Resolved", "Closed");
    /** statut actuel → statuts autorisés ensuite. */
    private static final Map<String, Set<String>> NEXT = Map.of(
            "Open", Set.of(),                         // d'abord attribuer (ce qui passe en « In progress »)
            "In progress", Set.of("Resolved"),
            "Resolved", Set.of("Closed"),
            "Closed", Set.of());

    private final SafetyRepository repo;
    private final StaffRepository staff;
    private final OrganisationRepository orgs;
    private final AccessLogService accessLog;

    public SafetyService(SafetyRepository repo, StaffRepository staff, OrganisationRepository orgs,
                         AccessLogService accessLog) {
        this.repo = repo;
        this.staff = staff;
        this.orgs = orgs;
        this.accessLog = accessLog;
    }

    public List<SafetyEventView> queue(StaffUser me, String status) {
        me.requireRole(StaffUser.SAFETY_REVIEWER);
        String s = status == null || status.isBlank() ? null : status.trim();
        if (s != null && !STATUSES.contains(s)) {
            throw bad("INVALID_STATUS", "Statut invalide (Open, In progress, Resolved ou Closed).");
        }
        List<SafetyEventView> rows = repo.list(s);
        accessLog.record(me, "safety_events", "list" + (s == null ? "" : " " + s), "Read", PURPOSE);
        return rows;
    }

    public SafetyEventView get(StaffUser me, String eventId) {
        me.requireRole(StaffUser.SAFETY_REVIEWER);
        SafetyEventView e = load(eventId);
        accessLog.record(me, "safety_events", e.eventId(), "Read", PURPOSE);
        return e;
    }

    @Transactional
    public SafetyEventView assign(StaffUser me, String eventId, AssignRequest request) {
        me.requireRole(StaffUser.SAFETY_REVIEWER);
        SafetyEventView e = load(eventId);
        String target = request != null && request.reviewerId() != null ? request.reviewerId() : null;
        if (target == null) {
            if (me.isAdmin()) {
                throw bad("REVIEWER_REQUIRED", "Indiquez le référent à qui attribuer l'événement.");
            }
            target = me.staffId();
        }
        if (!me.isAdmin() && !target.equals(me.staffId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN_ROLE",
                    "Vous ne pouvez vous attribuer que vos propres événements.");
        }
        String role = staff.activeRole(target).orElse(null);
        if (!StaffUser.SAFETY_REVIEWER.equals(role)) {
            throw bad("INVALID_REVIEWER", "Le référent doit être un Safety reviewer actif.");
        }
        if (repo.assign(UUID.fromString(e.eventId()), target) == 0) {
            throw conflict("INVALID_STATE", "L'événement est déjà résolu ou clos.");
        }
        accessLog.record(me, "safety_events", e.eventId(), "Edit", PURPOSE);
        return load(eventId);
    }

    @Transactional
    public SafetyEventView updateStatus(StaffUser me, String eventId, UpdateStatusRequest r) {
        me.requireRole(StaffUser.SAFETY_REVIEWER);
        if (r == null || r.status() == null) {
            throw bad("STATUS_REQUIRED", "Le nouveau statut est obligatoire.");
        }
        SafetyEventView e = load(eventId);
        if (e.reviewerId() == null) {
            throw conflict("ASSIGN_FIRST", "Attribuez d'abord l'événement à un référent.");
        }
        if (!me.isAdmin() && !me.staffId().equals(e.reviewerId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ASSIGNED",
                    "Cet événement est attribué à un autre référent.");
        }
        if (!NEXT.getOrDefault(e.status(), Set.of()).contains(r.status())) {
            throw conflict("INVALID_TRANSITION", "Passage impossible de « " + e.status() + " » à « "
                    + r.status() + " ».");
        }
        if ("Resolved".equals(r.status()) && r.actionTaken() == null && e.actionTaken() == null) {
            throw bad("ACTION_REQUIRED", "Indiquez l'action menée avant de résoudre l'événement.");
        }
        if (r.orgId() != null && orgs.findById(r.orgId()).isEmpty()) {
            throw bad("INVALID_ORG", "Service inconnu.");
        }
        repo.updateStatus(UUID.fromString(e.eventId()), r.status(), r.actionTaken(), r.orgId(),
                r.referralOutcome());
        accessLog.record(me, "safety_events", e.eventId(), "Edit", PURPOSE);
        return load(eventId);
    }

    private SafetyEventView load(String eventId) {
        UUID id;
        try {
            id = UUID.fromString(eventId);
        } catch (IllegalArgumentException ex) {
            throw notFound();
        }
        return repo.find(id).orElseThrow(SafetyService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Événement introuvable.");
    }

    private static ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    private static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
