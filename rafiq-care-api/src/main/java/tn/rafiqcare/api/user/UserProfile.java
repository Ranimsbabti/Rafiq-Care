package tn.rafiqcare.api.user;

import java.time.LocalDate;
import java.util.UUID;

/** Contenu de la table users : jamais de téléphone ni de nom ici. */
public record UserProfile(UUID userPid, String ageBand, String governorate, String preferredLanguage,
                          LocalDate registrationDate, LocalDate lastActiveDate) {}
