package tn.rafiqcare.api.staff;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.organisation.OrganisationService;
import tn.rafiqcare.api.organisation.OrganisationView;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffOrgDtos.*;

import java.util.LinkedHashSet;
import java.util.List;

/** B4 : gestion de l'annuaire (Content team, Data steward, Admin). */
@Service
public class StaffOrgService {

    private final OrganisationRepository repo;
    private final OrganisationService readService;

    public StaffOrgService(OrganisationRepository repo, OrganisationService readService) {
        this.repo = repo;
        this.readService = readService;
    }

    public List<OrganisationView> search(StaffUser me, String governorate, String serviceType) {
        allow(me);
        return readService.search(governorate, serviceType);
    }

    public ReverifyAlert alerts(StaffUser me) {
        allow(me);
        List<OrganisationView> items = repo.toReverify();
        return new ReverifyAlert(items.size(), items);
    }

    @Transactional
    public OrganisationView create(StaffUser me, OrgRequest r) {
        allow(me);
        if (r.verificationMethod() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VERIFICATION_REQUIRED",
                    "Indiquez comment le service a été vérifié (Phone call, Site visit ou Partner confirmation).");
        }
        String id = repo.insert(r.orgName().trim(), r.serviceType(), r.governorate(), blank(r.contactPhone()),
                blank(r.address()), r.cost(), r.verificationMethod());
        repo.replaceLanguages(id, distinct(r.languages()));
        return readService.get(id);
    }

    @Transactional
    public OrganisationView update(StaffUser me, String orgId, OrgRequest r) {
        allow(me);
        readService.get(orgId);   // 404 si inconnu
        repo.update(orgId, r.orgName().trim(), r.serviceType(), r.governorate(), blank(r.contactPhone()),
                blank(r.address()), r.cost());
        repo.replaceLanguages(orgId, distinct(r.languages()));
        return readService.get(orgId);
    }

    @Transactional
    public OrganisationView verify(StaffUser me, String orgId, VerifyRequest r) {
        allow(me);
        readService.get(orgId);
        repo.markVerified(orgId, r.verificationMethod());
        return readService.get(orgId);
    }

    private static void allow(StaffUser me) {
        me.requireRole(StaffUser.CONTENT_TEAM, StaffUser.DATA_STEWARD);
    }

    private static String blank(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static List<String> distinct(List<String> l) {
        return List.copyOf(new LinkedHashSet<>(l));
    }
}
