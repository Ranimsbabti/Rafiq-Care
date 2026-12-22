package tn.rafiqcare.api.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Formats JSON échangés avec l'application Android. */
public final class AuthDtos {

    private AuthDtos() {}

    private static final String GOVERNORATE =
            "TN-(11|12|13|14|21|22|23|31|32|33|34|41|42|43|51|52|53|61|71|72|73|81|82|83)";

    public record RegisterRequest(
            @NotBlank String phone,
            @NotNull Boolean ageConfirmed18Plus,
            @NotBlank @Pattern(regexp = "18-29|30-39|40-49|50-59|60\\+", message = "Tranche d'âge invalide") String ageBand,
            @NotBlank @Pattern(regexp = GOVERNORATE, message = "Gouvernorat invalide (code ISO TN-XX)") String governorate,
            @NotBlank @Pattern(regexp = tn.rafiqcare.api.common.Patterns.LANGUAGE, message = "Langue invalide") String preferredLanguage,
            @Size(max = 100) String displayName,
            @NotNull @Valid Consents consents) {

        /** Un écran par finalité. "serviceUse" est obligatoire, les deux autres sont facultatifs. */
        public record Consents(@NotNull Boolean serviceUse, Boolean healthData, Boolean survey) {}
    }

    public record RegisterResponse(String message) {}

    public record CodeRequest(@NotBlank String phone) {}

    /** devCode n'est rempli qu'en développement (app.sms.expose-code=true). */
    public record CodeResponse(String message, String devCode) {}

    public record VerifyRequest(
            @NotBlank String phone,
            @NotBlank @Pattern(regexp = "\\d{6}", message = "Le code comporte 6 chiffres") String code) {}

    public record TokenResponse(String accessToken, String tokenType, long expiresInSeconds) {}
}
