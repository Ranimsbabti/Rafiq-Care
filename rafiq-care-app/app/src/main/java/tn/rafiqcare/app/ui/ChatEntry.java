package tn.rafiqcare.app.ui;

import java.util.Collections;
import java.util.List;

import tn.rafiqcare.app.data.ApiModels;

/** Une bulle du chat. */
final class ChatEntry {

    final boolean fromUser;
    final String text;
    /** null pour une bulle locale (accueil, erreur d'envoi) : elle ne peut pas être notée. */
    String messageId;
    /** Note de 1 à 5, 0 = pas encore notée. */
    int rating;
    boolean distress;
    /** Vrai si l'envoi a échoué faute de réseau : on propose l'annuaire, lisible hors ligne. */
    boolean notSent;
    List<ApiModels.KbItem> sheets = Collections.emptyList();
    List<ApiModels.Organisation> help = Collections.emptyList();

    private ChatEntry(boolean fromUser, String text) {
        this.fromUser = fromUser;
        this.text = text;
    }

    static ChatEntry user(String text) {
        return new ChatEntry(true, text);
    }

    static ChatEntry local(String text) {
        return new ChatEntry(false, text);
    }

    static ChatEntry reply(ApiModels.ChatReply r) {
        ChatEntry e = new ChatEntry(false, r.text);
        e.messageId = r.messageId;
        e.distress = r.distress;
        if (r.kbItems != null) e.sheets = r.kbItems;
        if (r.helpResources != null) e.help = r.helpResources;
        return e;
    }

    /** L'historique garde le texte et la première fiche, pas la liste des services d'aide. */
    static ChatEntry history(ApiModels.ChatMessage m) {
        boolean user = "User".equals(m.senderRole);
        ChatEntry e = new ChatEntry(user, m.text);
        if (!user) {
            // Une réponse écrite par une personne de l'équipe ne se note pas.
            e.messageId = "AI".equals(m.senderRole) ? m.messageId : null;
            e.rating = m.feedback == null ? 0 : m.feedback;
            e.distress = m.distress;
            if (m.contentId != null) {
                ApiModels.KbItem sheet = new ApiModels.KbItem();
                sheet.contentId = m.contentId;
                e.sheets = Collections.singletonList(sheet);
            }
        }
        return e;
    }
}
