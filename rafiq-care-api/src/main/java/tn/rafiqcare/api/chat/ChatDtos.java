package tn.rafiqcare.api.chat;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import tn.rafiqcare.api.kb.KbSummary;
import tn.rafiqcare.api.organisation.OrganisationView;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class ChatDtos {

    private ChatDtos() {}

    public record SendMessageRequest(
            @NotBlank(message = "Le message est vide.")
            @Size(max = 1000, message = "Message trop long (1000 caractères maximum).")
            String text) {}

    public record SessionView(UUID sessionId, OffsetDateTime startedAt) {}

    public record MessageView(UUID messageId, String senderRole, String text, OffsetDateTime timestamp,
                              String contentId, boolean distress, Integer feedback) {}

    /** Avis de l'utilisatrice sur une réponse du chat. */
    public record FeedbackRequest(
            @NotNull(message = "La note est obligatoire.")
            @Min(value = 1, message = "La note va de 1 à 5.")
            @Max(value = 5, message = "La note va de 1 à 5.")
            Integer rating) {}

    /** Réponse du chat : texte, fiches proposées, et services d'aide si détresse détectée. */
    public record ChatReply(UUID messageId, String text, String language, boolean distress,
                            List<KbSummary> kbItems, List<OrganisationView> helpResources) {}
}
