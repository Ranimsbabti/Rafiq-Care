package tn.rafiqcare.api.health;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import tn.rafiqcare.api.common.Patterns;
import tn.rafiqcare.api.kb.KbItemView;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

/** Formats JSON de l'espace santé. Chaque champ du parcours peut valoir « Prefer not to say » ou rester vide. */
public final class HealthDtos {

    private HealthDtos() {}

    public record HealthProfileRequest(
            @Pattern(regexp = Patterns.CANCER_TYPE, message = "Type de cancer invalide") String cancerType,
            @Pattern(regexp = Patterns.CARE_PHASE, message = "Étape du parcours invalide") String carePhase,
            @Pattern(regexp = Patterns.DIAGNOSIS_BAND, message = "Ancienneté du diagnostic invalide") String diagnosisPeriodBand,
            @Min(value = 1950, message = "Année trop ancienne") @Max(value = 2100, message = "Année invalide") Integer diagnosisYear,
            @Pattern(regexp = Patterns.FACILITY_TYPE, message = "Type de structure invalide") String facilityType,
            Boolean fertilityInfoInterest,
            @Size(max = 8, message = "Trop de traitements")
            List<@Pattern(regexp = Patterns.TREATMENT, message = "Traitement invalide") String> treatments) {}

    public record HealthProfileResponse(String cancerType, String carePhase, String diagnosisPeriodBand,
                                        Integer diagnosisYear, String facilityType, Boolean fertilityInfoInterest,
                                        List<String> treatments, OffsetDateTime updatedAt) {}

    public record CheckinRequest(
            @NotNull(message = "La date est obligatoire") LocalDate date,
            @Size(max = 11, message = "Trop d'effets secondaires")
            List<@Pattern(regexp = Patterns.SIDE_EFFECT, message = "Effet secondaire invalide") String> sideEffects) {}

    public record CheckinResponse(UUID checkinId, LocalDate date, List<String> sideEffects) {}

    /** interested = false : l'utilisatrice n'a pas demandé d'informations, la liste est vide. */
    public record FertilityResponse(boolean interested, List<KbItemView> items) {}
}
