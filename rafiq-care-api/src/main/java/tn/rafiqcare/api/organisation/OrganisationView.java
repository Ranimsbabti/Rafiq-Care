package tn.rafiqcare.api.organisation;

import java.time.LocalDate;
import java.util.List;

/** Fiche de l'annuaire. verifiedDate permet d'afficher « dernière vérification » (M6). */
public record OrganisationView(String orgId, String orgName, String serviceType, String governorate,
                               String contactPhone, String address, String cost, LocalDate verifiedDate,
                               String verificationMethod, List<String> languages) {}
