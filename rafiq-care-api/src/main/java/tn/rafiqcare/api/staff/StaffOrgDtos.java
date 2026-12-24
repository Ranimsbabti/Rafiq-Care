package tn.rafiqcare.api.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.rafiqcare.api.common.Patterns;
import tn.rafiqcare.api.organisation.OrganisationView;

import java.util.List;

public final class StaffOrgDtos {

    private StaffOrgDtos() {}

    public static final String SERVICE_TYPE =
            "Oncology|Psychological|Legal|Fertility|Financial|Peers|Prosthetics and wigs|Transport|CNAM aid";
    public static final String VERIFICATION = "Phone call|Site visit|Partner confirmation";

    public record OrgRequest(
            @NotBlank @Size(max = 200) String orgName,
            @NotBlank @Pattern(regexp = SERVICE_TYPE, message = "Type de service invalide") String serviceType,
            @NotBlank @Pattern(regexp = Patterns.GOVERNORATE, message = "Gouvernorat invalide") String governorate,
            @Pattern(regexp = "^[+0-9 ]{8,20}$", message = "Téléphone invalide") String contactPhone,
            @Size(max = 500) String address,
            @Pattern(regexp = "Free|Covered by CNAM|Paid|Unknown", message = "Coût invalide") String cost,
            @NotEmpty @Size(max = 3) List<@Pattern(regexp = Patterns.LANGUAGE, message = "Langue invalide") String> languages,
            @Pattern(regexp = VERIFICATION, message = "Méthode de vérification invalide")
            String verificationMethod) {}

    public record VerifyRequest(
            @NotBlank @Pattern(regexp = VERIFICATION, message = "Méthode de vérification invalide")
            String verificationMethod) {}

    /** Alerte « plus de 12 mois sans vérification ». */
    public record ReverifyAlert(int count, List<OrganisationView> items) {}
}
