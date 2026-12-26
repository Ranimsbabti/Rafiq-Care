package tn.rafiqcare.api.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.rafiqcare.api.common.Patterns;

import java.time.LocalDate;

public final class StaffKbDtos {

    private StaffKbDtos() {}

    public static final String SOURCE_TYPE =
            "Guideline|Peer-reviewed article|Institutional site|Clinical expert|Patient association";

    /** Contenu d'une fiche (création, ou modification qui produit une nouvelle version). */
    public record KbDraftRequest(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 50) String topic,
            @NotBlank @Size(max = 20000) String contentText,
            @NotBlank @Pattern(regexp = Patterns.LANGUAGE, message = "Langue invalide") String language,
            @NotBlank @Pattern(regexp = SOURCE_TYPE, message = "Type de source invalide") String sourceType,
            @NotBlank @Size(max = 2000) String sourceReference,
            @Pattern(regexp = "High|Moderate|Low|Expert opinion", message = "Niveau de preuve invalide")
            String evidenceLevel,
            @Pattern(regexp = "Applies|Needs adaptation|Not applicable", message = "Applicabilité invalide")
            String localApplicability) {}

    /** Approbation : date d'expiration facultative (par défaut 12 mois). */
    public record ApproveRequest(LocalDate expiryDate) {}

    public record StaffKbView(String contentId, String title, String topic, String contentText, String language,
                              String sourceType, String sourceReference, String evidenceLevel,
                              String localApplicability, String version, String status,
                              String clinicalReviewer, LocalDate reviewDate, LocalDate expiryDate,
                              String supersededBy, boolean fictional) {}
}
