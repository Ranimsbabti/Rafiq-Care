package tn.rafiqcare.api.kb;

import java.time.LocalDate;

/** Fiche d'information validée, telle qu'elle est montrée à l'utilisatrice. */
public record KbItemView(String contentId, String title, String topic, String language, String contentText,
                         String sourceType, String sourceReference, String evidenceLevel,
                         LocalDate reviewDate, boolean fictional) {}
