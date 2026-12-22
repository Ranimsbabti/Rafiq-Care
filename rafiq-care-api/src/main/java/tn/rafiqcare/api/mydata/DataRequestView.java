package tn.rafiqcare.api.mydata;

import java.time.LocalDate;

/** Demande de l'utilisatrice (accès, suppression...) ; status vaut Open ou Closed. */
public record DataRequestView(String requestId, String recordType, LocalDate receivedAt, LocalDate closedAt,
                              String outcome, String status) {}
