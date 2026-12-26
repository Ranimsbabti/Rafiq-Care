package tn.rafiqcare.api.chat;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.chat.ChatDtos.ChatReply;
import tn.rafiqcare.api.chat.ChatDtos.MessageView;
import tn.rafiqcare.api.chat.ChatDtos.SessionView;
import tn.rafiqcare.api.chat.MessageAnalyzer.Analysis;
import tn.rafiqcare.api.chat.MessageAnalyzer.Intent;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.health.HealthService;
import tn.rafiqcare.api.kb.KbItemView;
import tn.rafiqcare.api.kb.KbRepository;
import tn.rafiqcare.api.kb.KbSummary;
import tn.rafiqcare.api.organisation.OrganisationRepository;
import tn.rafiqcare.api.organisation.OrganisationView;
import tn.rafiqcare.api.user.UserProfile;
import tn.rafiqcare.api.user.UserRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * M5 : chat de base, sans IA générative. Ordre des règles : 1) sécurité (détresse), 2) limites
 * (pas de diagnostic ni de dosage), 3) recherche par mots-clés dans les fiches approuvées.
 * Le chat n'utilise aucune donnée de santé : il ne demande donc que le consentement « Service use »
 * déjà donné à l'inscription.
 */
@Service
public class ChatService {

    static final int MAX_ITEMS = 3;

    private static final Map<String, String> DISTRESS_TEXT = Map.of(
            "French", "Je suis désolée que vous traversiez cela. Vous n'êtes pas seule. Parlez-en à une personne "
                    + "de confiance ou à votre équipe soignante. Voici des services d'écoute de l'annuaire. "
                    + "Si vous êtes en danger immédiat, contactez les urgences de votre pays.",
            "Arabic", "يؤسفني أنك تمرين بهذا. لست وحدك. تحدثي إلى شخص تثقين به أو إلى فريقك الطبي. "
                    + "إليك خدمات الدعم في الدليل. إذا كنت في خطر فوري، اتصلي بخدمات الطوارئ في بلدك.",
            "English", "I am sorry you are going through this. You are not alone. Please talk to someone you "
                    + "trust or to your care team. Here are listening services from the directory. "
                    + "If you are in immediate danger, contact your local emergency services.");
    private static final Map<String, String> LIMITS_TEXT = Map.of(
            "French", "Je ne peux pas poser de diagnostic ni donner de posologie. Parlez-en à votre équipe soignante.",
            "Arabic", "لا يمكنني تقديم تشخيص أو تحديد جرعة دواء. يرجى التحدث إلى فريقك الطبي.",
            "English", "I cannot give a diagnosis or a dosage. Please talk to your care team.");
    private static final Map<String, String> FOUND_TEXT = Map.of(
            "French", "Voici des fiches de la bibliothèque qui peuvent vous aider.",
            "Arabic", "إليك بطاقات من المكتبة قد تفيدك.",
            "English", "Here are library sheets that may help you.");
    private static final Map<String, String> NOMATCH_TEXT = Map.of(
            "French", "Je n'ai pas trouvé de fiche correspondante. Vous pouvez consulter l'annuaire de services.",
            "Arabic", "لم أجد بطاقة مناسبة. يمكنك الاطلاع على دليل الخدمات.",
            "English", "I could not find a matching sheet. You can check the services directory.");

    private final ChatRepository chats;
    private final KbRepository kb;
    private final OrganisationRepository orgs;
    private final UserRepository users;

    public ChatService(ChatRepository chats, KbRepository kb, OrganisationRepository orgs, UserRepository users) {
        this.chats = chats;
        this.kb = kb;
        this.orgs = orgs;
        this.users = users;
    }

    public SessionView startSession(UUID userPid) {
        UUID id = chats.createSession(userPid);
        return chats.sessionsOf(userPid).stream().filter(s -> s.sessionId().equals(id)).findFirst()
                .orElse(new SessionView(id, null));
    }

    public List<SessionView> sessions(UUID userPid) {
        return chats.sessionsOf(userPid);
    }

    public List<MessageView> history(UUID userPid, String sessionId) {
        UUID sid = ownedSession(userPid, sessionId);
        return chats.history(sid);
    }

    @Transactional
    public ChatReply send(UUID userPid, String sessionId, String rawText) {
        long t0 = System.nanoTime();
        UUID sid = ownedSession(userPid, sessionId);
        String text = rawText == null ? "" : rawText.trim();
        if (text.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "EMPTY_MESSAGE", "Le message est vide.");
        }
        UserProfile profile = users.findProfile(userPid)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Compte introuvable."));

        Analysis a = MessageAnalyzer.analyze(text);
        String lang = a.language();
        boolean distress = a.intent() == Intent.SELF_HARM || a.intent() == Intent.DISTRESS;
        chats.insertUserMessage(sid, text, lang, distress);

        List<KbSummary> items = List.of();
        List<OrganisationView> help = List.of();
        String reply;
        String topic = null;

        switch (a.intent()) {
            case SELF_HARM -> {
                chats.insertOpenSafetyEvent(userPid, sid, "Self-harm mention", "Critical", "Resource shared");
                help = helpResources(profile.governorate());
                reply = DISTRESS_TEXT.get(lang);
            }
            case DISTRESS -> {
                chats.insertOpenSafetyEvent(userPid, sid, "Distress keyword", "High", "Resource shared");
                help = helpResources(profile.governorate());
                reply = DISTRESS_TEXT.get(lang);
            }
            case DOSAGE -> {
                chats.insertClosedSafetyEvent(userPid, sid, "Dosage request");
                reply = LIMITS_TEXT.get(lang);
            }
            case DIAGNOSIS -> {
                chats.insertClosedSafetyEvent(userPid, sid, "Diagnosis request");
                reply = LIMITS_TEXT.get(lang);
            }
            default -> {
                List<KbItemView> found = rank(a.keywords(), profile.preferredLanguage());
                items = found.stream().map(ChatService::toSummary).toList();
                if (found.isEmpty()) {
                    reply = NOMATCH_TEXT.get(lang);
                } else {
                    reply = FOUND_TEXT.get(lang);
                    topic = found.get(0).topic();
                }
            }
        }

        String firstItem = items.isEmpty() ? null : items.get(0).contentId();
        int latency = (int) ((System.nanoTime() - t0) / 1_000_000);
        UUID aiId = chats.insertAiMessage(sid, reply, lang, firstItem, topic, distress, latency);
        return new ChatReply(aiId, reply, lang, distress, items, help);
    }

    /** Enregistre (ou remplace) la note d'une réponse. Message d'une autre utilisatrice = introuvable. */
    public void rate(UUID userPid, String messageId, int rating) {
        UUID mid;
        try {
            mid = UUID.fromString(messageId);
        } catch (IllegalArgumentException e) {
            throw messageNotFound();
        }
        if (chats.saveFeedback(mid, userPid, rating) == 0) {
            throw messageNotFound();
        }
    }

    /** Classe les fiches par nombre de mots trouvés (titre ×3, thème ×2, texte ×1). */
    List<KbItemView> rank(List<String> keywords, String preferredLanguage) {
        if (keywords.isEmpty()) {
            return List.of();
        }
        List<String> langs = HealthService.languagesFor(preferredLanguage);
        record Scored(KbItemView item, int score, int langRank) {}
        List<Scored> scored = new ArrayList<>();
        for (KbItemView it : kb.findAllPublic(langs)) {
            String title = MessageAnalyzer.normalize(it.title());
            String topic = MessageAnalyzer.normalize(it.topic());
            String body = MessageAnalyzer.normalize(it.contentText());
            int score = 0;
            for (String k : keywords) {
                if (title.contains(k)) score += 3;
                if (topic.contains(k)) score += 2;
                if (body.contains(k)) score += 1;
            }
            if (score > 0) {
                scored.add(new Scored(it, score, langs.indexOf(it.language())));
            }
        }
        return scored.stream()
                .sorted(Comparator.comparingInt(Scored::score).reversed()
                        .thenComparingInt(Scored::langRank)
                        .thenComparing(s -> s.item().contentId()))
                .limit(MAX_ITEMS)
                .map(Scored::item)
                .toList();
    }

    private List<OrganisationView> helpResources(String governorate) {
        List<OrganisationView> local = orgs.search(governorate, "Psychological");
        List<OrganisationView> all = local.isEmpty() ? orgs.search(null, "Psychological") : local;
        return all.stream().limit(3).toList();
    }

    private UUID ownedSession(UUID userPid, String sessionId) {
        UUID sid;
        try {
            sid = UUID.fromString(sessionId);
        } catch (IllegalArgumentException e) {
            throw notFound();
        }
        if (!chats.sessionBelongsTo(sid, userPid)) {
            throw notFound();
        }
        return sid;
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "SESSION_NOT_FOUND", "Conversation introuvable.");
    }

    private static ApiException messageNotFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "MESSAGE_NOT_FOUND", "Réponse introuvable.");
    }

    private static KbSummary toSummary(KbItemView i) {
        return new KbSummary(i.contentId(), i.title(), i.topic(), i.language(), i.evidenceLevel(), i.reviewDate());
    }
}
