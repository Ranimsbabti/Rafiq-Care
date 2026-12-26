package tn.rafiqcare.api.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.config.AppProperties;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Code SMS SIMULÉ: aucun SMS n'est envoyé, le code est écrit dans le journal du serveur
 * (et renvoyé dans la réponse seulement si app.sms.expose-code = true, en développement).
 * Les codes sont gardés en mémoire : 6 chiffres, valables quelques minutes, 5 essais maximum.
 */
@Service
public class SmsCodeService {

    private static final Logger log = LoggerFactory.getLogger(SmsCodeService.class);
    private static final int MAX_ATTEMPTS = 5;

    private record Entry(String code, Instant expiresAt, int attempts) {}

    private final Map<String, Entry> codes = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final long ttlSeconds;

    public SmsCodeService(AppProperties props) {
        this.ttlSeconds = props.sms().codeTtlSeconds();
    }

    /** La clé est le hash du téléphone : le numéro lui-même n'est jamais gardé ni journalisé. */
    public String issue(String phoneHash) {
        String code = String.format("%06d", random.nextInt(1_000_000));
        codes.put(phoneHash, new Entry(code, Instant.now().plusSeconds(ttlSeconds), 0));
        log.info("[SMS SIMULÉ] code de connexion : {}", code);
        return code;
    }

    public boolean verify(String phoneHash, String candidate) {
        Entry e = codes.get(phoneHash);
        if (e == null) return false;
        if (Instant.now().isAfter(e.expiresAt()) || e.attempts() >= MAX_ATTEMPTS) {
            codes.remove(phoneHash);
            return false;
        }
        boolean ok = MessageDigest.isEqual(e.code().getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
        if (ok) {
            codes.remove(phoneHash);
        } else {
            codes.put(phoneHash, new Entry(e.code(), e.expiresAt(), e.attempts() + 1));
        }
        return ok;
    }
}
