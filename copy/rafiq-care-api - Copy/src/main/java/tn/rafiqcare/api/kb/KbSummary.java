package tn.rafiqcare.api.kb;

import java.time.LocalDate;

/** Ligne de la liste des fiches (sans le texte complet, pour une liste légère). */
public record KbSummary(String contentId, String title, String topic, String language,
                        String evidenceLevel, LocalDate reviewDate) {}
