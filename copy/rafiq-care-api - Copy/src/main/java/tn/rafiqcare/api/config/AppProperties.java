package tn.rafiqcare.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Réglages lus dans application.yml (préfixe "app")*/
@ConfigurationProperties(prefix = "app")
public record AppProperties(Security security, Consent consent, Sms sms) {

    public record Security(String jwtSecret, String encKey, String phonePepper, long jwtMinutes) {}

    public record Consent(String currentVersion) {}

    public record Sms(boolean exposeCode, long codeTtlSeconds) {}
}
