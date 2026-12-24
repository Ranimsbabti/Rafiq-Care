package tn.rafiqcare.api.staff;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffRequestDtos.*;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * B5 : traitement des demandes des utilisatrices (accès, rectification, suppression, retrait de
 * consentement, incident). Réservé au Data steward (et à l'Admin). Chaque consultation est journalisée (B6).
 * La clôture enregistre la date et le résultat ; l'effacement effectif des données reste une opération
 * manuelle de l'équipe (documentée dans le résultat).
 */
@Service
public class StaffRequestService {

    private static final Pattern REQUEST_ID = Pattern.compile("^REQ-[0-9]{3}$");
    private static final Set<String> TYPES = Set.of("Access request", "Rectification", "Deletion request",
            "Consent withdrawal", "Incident / breach");

    private final StaffRequestRepository repo;
    private final AccessLogService accessLog;

    public StaffRequestService(StaffRequestRepository repo, AccessLogService accessLog) {
        this.repo = repo;
        this.accessLog = accessLog;
    }

    public List<DataRequestStaffView> list(StaffUser me, String status, String type, String purpose) {
        me.requireRole(StaffUser.DATA_STEWARD);
        String s = blank(status);
        if (s != null && !Set.of("Open", "Closed").contains(s)) {
            throw bad("INVALID_STATUS", "Statut invalide (Open ou Closed).");
        }
        String t = blank(type);
        if (t != null && !TYPES.contains(t)) {
            throw bad("INVALID_TYPE", "Type de demande invalide.");
        }
        List<DataRequestStaffView> rows = repo.list(s, t);
        accessLog.record(me, "data_requests", "list", "Read", purpose(purpose));
        return rows;
    }

    @Transactional
    public DataRequestStaffView get(StaffUser me, String requestId, String purpose) {
        me.requireRole(StaffUser.DATA_STEWARD);
        DataRequestStaffView r = load(requestId);
        accessLog.record(me, "data_requests", r.requestId(), "Read", purpose(purpose));
        return r;
    }

    @Transactional
    public DataRequestStaffView assign(StaffUser me, String requestId) {
        me.requireRole(StaffUser.DATA_STEWARD);
        DataRequestStaffView r = load(requestId);
        if (r.handledBy() != null && !r.handledBy().equals(me.staffId()) && !me.isAdmin()) {
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_ASSIGNED", "Demande déjà prise en charge.");
        }
        if (repo.assign(requestId, me.staffId()) == 0) {
            throw conflict();
        }
        accessLog.record(me, "data_requests", requestId, "Edit", "Support");
        return load(requestId);
    }

    @Transactional
    public DataRequestStaffView close(StaffUser me, String requestId, CloseRequest body) {
        me.requireRole(StaffUser.DATA_STEWARD);
        DataRequestStaffView r = load(requestId);
        if (r.closedAt() != null) {
            throw conflict();
        }
        if (r.handledBy() != null && !r.handledBy().equals(me.staffId()) && !me.isAdmin()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "NOT_ASSIGNED", "Demande prise en charge par un collègue.");
        }
        if ("Incident / breach".equals(r.recordType()) && body.inpdpNotified() == null) {
            throw bad("INPDP_REQUIRED", "Pour un incident, indiquez si l'INPDP a été notifiée (inpdpNotified).");
        }
        if (repo.close(requestId, me.staffId(), body.outcome().trim(), body.inpdpNotified()) == 0) {
            throw conflict();
        }
        accessLog.record(me, "data_requests", requestId, "Edit", "Support");
        return load(requestId);
    }

    private DataRequestStaffView load(String requestId) {
        if (requestId == null || !REQUEST_ID.matcher(requestId).matches()) {
            throw notFound();
        }
        return repo.find(requestId).orElseThrow(StaffRequestService::notFound);
    }

    private static String purpose(String p) {
        String v = blank(p);
        if (v == null) {
            return "Support";
        }
        if (!AccessLogService.PURPOSES.contains(v)) {
            throw bad("INVALID_PURPOSE", "Finalité invalide (Safety follow-up, Support, Analysis, Maintenance, Audit, Other).");
        }
        return v;
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "REQUEST_NOT_FOUND", "Demande introuvable.");
    }

    private static ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    private static ApiException conflict() {
        return new ApiException(HttpStatus.CONFLICT, "INVALID_STATE", "La demande est déjà clôturée.");
    }
}
