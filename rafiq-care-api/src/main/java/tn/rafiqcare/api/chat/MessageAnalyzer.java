package tn.rafiqcare.api.chat;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Analyse d'un message par règles simples (pas d'IA) : détection de la langue, de la détresse,
 * des demandes de diagnostic ou de dosage, et extraction des mots-clés pour la recherche en
 * bibliothèque. Classe pure (aucune base de données) : facile à tester.
 *
 * <p>ATTENTION : les listes de mots ci-dessous sont des listes DE DÉMONSTRATION écrites par
 * l'étudiante. Les vraies listes doivent être fournies et validées par l'encadrant / l'équipe
 * CHIFAA avant tout usage réel.
 */
public final class MessageAnalyzer {

    /** Ce que le message demande ; l'ordre de la liste = ordre de priorité (la sécurité d'abord). */
    public enum Intent { SELF_HARM, DISTRESS, DOSAGE, DIAGNOSIS, QUESTION }

    public record Analysis(Intent intent, String language, List<String> keywords) {}

    // --- mots-clés DE DÉMONSTRATION (à remplacer par la liste validée par CHIFAA) ---
    private static final List<String> SELF_HARM = normalizeAll(List.of(
            "suicide", "me tuer", "en finir avec", "envie de mourir",
            "kill myself", "want to die", "end my life",
            "انتحار", "اموت", "نموت", "اقتل نفسي"));
    private static final List<String> DISTRESS = normalizeAll(List.of(
            "n'en peux plus", "sans espoir", "desespere", "desespoir", "decourage", "angoisse",
            "hopeless", "can't take it", "cannot take it", "discouraged", "desperate", "completely alone",
            "يأس", "بلا أمل", "وحدي", "وحيدة", "لم أعد أتحمل", "ما عادش نقدر",  "تعبت برشا","تعبت كثيرا"));
    private static final List<String> DOSAGE = normalizeAll(List.of(
            "quelle dose", "posologie", "combien de comprimes", "what dose", "dosage",
            "how many pills", "how much should i take",
            "جرعة", "قداش لازم نشرب"));
    private static final List<String> DIAGNOSIS = normalizeAll(List.of(
            "recidive", "est-ce un cancer", "mon diagnostic", "has my cancer come back",
            "recurrence", "do i have cancer", "مصابة", "رجعلي", "عودة المرض"));

    private static final Set<String> EN_WORDS = Set.of("the", "what", "how", "my", "can", "do", "is", "are",
            "you", "have", "about", "information", "please", "would", "like", "some", "explain", "this", "i", "want", "feel", "should", "anymore", "very", "take", "medicine");
    private static final Set<String> FR_WORDS = Set.of("le", "la", "les", "je", "un", "une", "des", "est",
            "pour", "sur", "mon", "ma", "quelle", "comment", "du", "que", "sujet", "voudrais", "informations");
    private static final Set<String> STOPWORDS = Set.of(
            "les", "des", "une", "est", "pour", "sur", "mon", "que", "qui", "dans", "avec", "pas", "vous",
            "nous", "sujet", "theme", "voudrais", "informations", "information", "pouvez", "expliquer",
            "the", "and", "for", "what", "how", "about", "would", "like", "some", "can", "you", "this",
            "that", "with", "please", "explain", "topic");

    private MessageAnalyzer() {}

    public static Analysis analyze(String text) {
        String n = normalize(text);
        Intent intent = Intent.QUESTION;
        if (containsAny(n, SELF_HARM)) {
            intent = Intent.SELF_HARM;
        } else if (containsAny(n, DISTRESS)) {
            intent = Intent.DISTRESS;
        } else if (containsAny(n, DOSAGE)) {
            intent = Intent.DOSAGE;
        } else if (containsAny(n, DIAGNOSIS)) {
            intent = Intent.DIAGNOSIS;
        }
        return new Analysis(intent, detectLanguage(text, n), keywords(n));
    }

    /** Minuscules, sans accents ni voyelles arabes, alef/ya/ta marbuta unifiés, apostrophes droites. */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        return t.replace('’', '\'')
                .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
                .replace('ى', 'ي').replace('ة', 'ه')
                .trim();
    }

    static String detectLanguage(String raw, String normalized) {
        if (raw != null && raw.codePoints().anyMatch(c -> c >= 0x0600 && c <= 0x06FF)) {
            return "Arabic";
        }
        int en = 0;
        int fr = 0;
        for (String w : normalized.split("[^\\p{L}']+")) {
            if (EN_WORDS.contains(w)) en++;
            if (FR_WORDS.contains(w)) fr++;
        }
        return en > fr ? "English" : "French";
    }

    static List<String> keywords(String normalized) {
        Set<String> out = new LinkedHashSet<>();
        for (String w : normalized.split("[^\\p{L}\\p{N}]+")) {
            if (w.length() >= 3 && !STOPWORDS.contains(w)) {
                out.add(w);
            }
            if (out.size() == 8) {
                break;
            }
        }
        return new ArrayList<>(out);
    }

    private static boolean containsAny(String text, List<String> needles) {
        for (String k : needles) {
            if (text.contains(k)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> normalizeAll(List<String> list) {
        return list.stream().map(MessageAnalyzer::normalize).toList();
    }
}
