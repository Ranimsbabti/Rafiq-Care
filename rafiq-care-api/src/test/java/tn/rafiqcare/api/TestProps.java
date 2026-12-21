package tn.rafiqcare.api;

import tn.rafiqcare.api.config.AppProperties;

import java.util.Base64;

/** Réglages FICTIFS réservés aux tests (aucun secret réel). */
public final class TestProps {

    private TestProps() {}

    public static final String ENC_KEY_B64 = Base64.getEncoder().encodeToString(new byte[32]);
    public static final String JWT_SECRET = "test-only-jwt-secret-0123456789-abcdef";
    public static final String PEPPER = "test-only-pepper-0123456789";

    public static AppProperties props() {
        return props(60, JWT_SECRET, PEPPER);
    }

    public static AppProperties props(long jwtMinutes, String jwtSecret, String pepper) {
        return new AppProperties(
                new AppProperties.Security(jwtSecret, ENC_KEY_B64, pepper, jwtMinutes),
                new AppProperties.Consent("v1.0"),
                new AppProperties.Sms(true, 300));
    }
}
