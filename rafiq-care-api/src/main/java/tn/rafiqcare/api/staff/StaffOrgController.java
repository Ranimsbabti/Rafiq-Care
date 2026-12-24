package tn.rafiqcare.api.staff;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.organisation.OrganisationView;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffOrgDtos.*;

import java.util.List;

/** B4 : gestion de l'annuaire. */
@RestController
@RequestMapping("/api/staff/organisations")
public class StaffOrgController {

    private final StaffOrgService orgs;

    public StaffOrgController(StaffOrgService orgs) {
        this.orgs = orgs;
    }

    @GetMapping
    public List<OrganisationView> search(@AuthenticationPrincipal StaffUser me,
                                         @RequestParam(required = false) String governorate,
                                         @RequestParam(required = false) String serviceType) {
        return orgs.search(me, governorate, serviceType);
    }

    @GetMapping("/alerts")
    public ReverifyAlert alerts(@AuthenticationPrincipal StaffUser me) {
        return orgs.alerts(me);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrganisationView create(@AuthenticationPrincipal StaffUser me, @Valid @RequestBody OrgRequest body) {
        return orgs.create(me, body);
    }

    @PutMapping("/{orgId}")
    public OrganisationView update(@AuthenticationPrincipal StaffUser me, @PathVariable String orgId,
                                   @Valid @RequestBody OrgRequest body) {
        return orgs.update(me, orgId, body);
    }

    @PostMapping("/{orgId}/verify")
    public OrganisationView verify(@AuthenticationPrincipal StaffUser me, @PathVariable String orgId,
                                   @Valid @RequestBody VerifyRequest body) {
        return orgs.verify(me, orgId, body);
    }
}
