package tn.rafiqcare.api.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;
import tn.rafiqcare.api.config.AppProperties;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/** Création et vérification des jetons JWT (signature HMAC-SHA256, durée limitée). */
@Service
public class JwtService {

    private final SecretKey key;
    private final long ttlSeconds;

    public JwtService(AppProperties props) {
        String secret = props.security().jwtSecret();
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("JWT_SECRET manquant ou trop court (32 caractères minimum)");
        }
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.ttlSeconds = props.security().jwtMinutes() * 60;
    }

    public String issue(UUID userPid, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(userPid.toString())
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key)
                .compact();
    }

    /** Jeton du personnel : sujet = staff_id (ex. CR-01), claim kind=staff pour ne jamais le confondre. */
    public String issueStaff(String staffId, String role) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(staffId)
                .claim("role", role)
                .claim("kind", "staff")
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusSeconds(ttlSeconds)))
                .signWith(key)
                .compact();
    }

    public Optional<StaffUser> verifyStaff(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            if (!"staff".equals(claims.get("kind", String.class))) {
                return Optional.empty();
            }
            return Optional.of(new StaffUser(claims.getSubject(), claims.get("role", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    /** Retourne l'identité si le jeton est valide (signature correcte, non expiré), sinon vide. */
    public Optional<AuthUser> verify(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
            return Optional.of(new AuthUser(UUID.fromString(claims.getSubject()), claims.get("role", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    public long ttlSeconds() {
        return ttlSeconds;
    }
}
