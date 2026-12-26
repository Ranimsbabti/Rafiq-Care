package tn.rafiqcare.api.kb;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.error.ApiException;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/** Module M4 : bibliothèque de contenus validés (lecture seule, fiches approuvées et non expirées). */
@Service
public class KbService {

    private static final Set<String> LANGUAGES = Set.of("Arabic", "French", "English");
    private static final Pattern CONTENT_ID = Pattern.compile("^KB-[0-9]{4}$");
    private static final int MAX_KEYWORD = 100;
    private static final int MAX_TOPIC = 50;

    private final KbRepository repo;

    public KbService(KbRepository repo) {
        this.repo = repo;
    }

    public List<KbSummary> list(String topic, String language, String keyword) {
        String t = blankToNull(topic);
        String l = blankToNull(language);
        String q = blankToNull(keyword);
        if (t != null && t.length() > MAX_TOPIC) {
            throw bad("INVALID_TOPIC", "Sujet invalide.");
        }
        if (l != null && !LANGUAGES.contains(l)) {
            throw bad("INVALID_LANGUAGE", "Langue invalide (Arabic, French ou English).");
        }
        if (q != null && q.length() > MAX_KEYWORD) {
            throw bad("INVALID_QUERY", "Le mot-clé est trop long (100 caractères maximum).");
        }
        return repo.search(t, l, q);
    }

    public KbItemView get(String contentId) {
        if (contentId == null || !CONTENT_ID.matcher(contentId).matches()) {
            throw notFound();
        }
        return repo.findById(contentId).orElseThrow(KbService::notFound);
    }

    public List<String> topics() {
        return repo.topics();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private static ApiException bad(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "KB_NOT_FOUND", "Fiche introuvable.");
    }
}
