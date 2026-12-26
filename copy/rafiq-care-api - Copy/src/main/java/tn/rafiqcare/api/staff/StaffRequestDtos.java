package tn.rafiqcare.api.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public final class StaffRequestDtos {

    private StaffRequestDtos() {}

    /** Demande d'une utilisatrice. userPid est le pseudonyme (jamais le nom ni le téléphone). */
    public record DataRequestStaffView(String requestId, String recordType, String userPid, String handledBy,
                                       LocalDate receivedAt, LocalDate closedAt, String outcome,
                                       boolean inpdpNotified, String status, int ageDays) {}

    public record CloseRequest(@NotBlank(message = "Le résultat du traitement est obligatoire")
                               @Size(max = 2000) String outcome,
                               Boolean inpdpNotified) {}
}
