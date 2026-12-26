package tn.rafiqcare.api.organisation;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** M6 : annuaire. Filtres facultatifs : ?governorate=TN-11&serviceType=Psychological */
@RestController
@RequestMapping("/api/organisations")
public class OrganisationController {

    private final OrganisationService organisations;

    public OrganisationController(OrganisationService organisations) {
        this.organisations = organisations;
    }

    @GetMapping
    public List<OrganisationView> search(@RequestParam(required = false) String governorate,
                                         @RequestParam(required = false) String serviceType) {
        return organisations.search(governorate, serviceType);
    }

    @GetMapping("/{orgId}")
    public OrganisationView get(@PathVariable String orgId) {
        return organisations.get(orgId);
    }
}
