package tn.rafiqcare.api.staff;

import jakarta.validation.constraints.Pattern;

import java.time.OffsetDateTime;

public final class SafetyDtos {

    private SafetyDtos() {}

    /** Événement de sécurité SANS l'identifiant de l'utilisatrice : le référent travaille sur la conversation. */
    public record SafetyEventView(String eventId, String sessionId, String reviewerId, String orgId,
                                  String triggerType, String severity, String actionTaken, String status,
                                  OffsetDateTime flaggedAt, OffsetDateTime resolvedAt, String referralOutcome,
                                  Long resolutionDelaySeconds) {}

    public record AssignRequest(@Pattern(regexp = "^[A-Z]{2}-[0-9]{2,3}$", message = "Code référent invalide")
                                String reviewerId) {}

    public record UpdateStatusRequest(
            @Pattern(regexp = "In progress|Resolved|Closed", message = "Statut invalide")
            String status,
            @Pattern(regexp = "Resource shared|Human contacted|Referral|None needed",
                    message = "Action invalide") String actionTaken,
            @Pattern(regexp = "^ORG-[0-9]{3}$", message = "Code service invalide") String orgId,
            @Pattern(regexp = "Contacted|Attended|Declined|Unknown|N/A", message = "Résultat invalide")
            String referralOutcome) {}
}
