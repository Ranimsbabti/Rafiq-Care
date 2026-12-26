package tn.rafiqcare.api.user;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import tn.rafiqcare.api.common.Patterns;

/** M2 : les trois champs modifiables du profil. Le téléphone et le nom ne passent jamais par ici. */
public record ProfileUpdateRequest(
        @NotBlank @Pattern(regexp = Patterns.AGE_BAND, message = "Tranche d'âge invalide") String ageBand,
        @NotBlank @Pattern(regexp = Patterns.GOVERNORATE, message = "Gouvernorat invalide (code ISO TN-XX)") String governorate,
        @NotBlank @Pattern(regexp = Patterns.LANGUAGE, message = "Langue invalide") String preferredLanguage) {}
