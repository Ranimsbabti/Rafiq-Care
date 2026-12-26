package tn.rafiqcare.api.survey;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class SurveyDtos {

    private SurveyDtos() {}

    public static final String NEED = "Information|Emotional|Financial|Legal|Fertility|Practical|Other";
    public static final String SOURCE = "Family|Peers|Association|Clinician|Online|CHIFAA";

    public static final List<String> NEED_OPTIONS =
            List.of("Information", "Emotional", "Financial", "Legal", "Fertility", "Practical", "Other");
    public static final List<String> SOURCE_OPTIONS =
            List.of("Family", "Peers", "Association", "Clinician", "Online", "CHIFAA");

    /** available = consentement « Survey » actif : l'application n'affiche l'enquête que dans ce cas. */
    public record SurveyInfo(boolean available, boolean alreadyAnswered, String wave,
                             List<String> unmetNeedOptions, List<String> supportSourceOptions) {}

    public record SurveyRequest(
            @Size(max = 7) List<@Pattern(regexp = NEED, message = "Besoin invalide") String> unmetNeeds,
            @Size(max = 6) List<@Pattern(regexp = SOURCE, message = "Source invalide") String> supportSources,
            @NotNull(message = "La satisfaction est obligatoire")
            @Min(value = 1, message = "De 1 à 5") @Max(value = 5, message = "De 1 à 5") Integer satisfaction,
            @Size(max = 2000, message = "2000 caractères maximum") String comment) {}

    public record SurveyView(UUID responseId, String wave, LocalDate date, List<String> unmetNeeds,
                             List<String> supportSources, Integer satisfaction, String comment) {}
}
