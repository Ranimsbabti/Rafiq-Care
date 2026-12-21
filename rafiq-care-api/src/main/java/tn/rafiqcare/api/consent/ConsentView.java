package tn.rafiqcare.api.consent;

import java.time.OffsetDateTime;

public record ConsentView(String consentId, String purpose, String version, String status,
                          OffsetDateTime givenAt, OffsetDateTime withdrawnAt) {}
