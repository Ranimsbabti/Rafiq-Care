package tn.rafiqcare.api.mydata;

import jakarta.validation.constraints.NotBlank;
import tn.rafiqcare.api.consent.ConsentView;
import tn.rafiqcare.api.game.GameDtos.AttemptView;
import tn.rafiqcare.api.health.HealthService.HealthExport;
import tn.rafiqcare.api.survey.SurveyDtos.SurveyView;
import tn.rafiqcare.api.user.UserProfile;

import java.time.OffsetDateTime;
import java.util.List;

public final class MyDataDtos {

    private MyDataDtos() {}

    /** purpose : "Health data" ou "Survey". */
    public record ConsentChangeRequest(@NotBlank(message = "La finalité est obligatoire") String purpose) {}

    /** health vaut null si le consentement santé n'est pas actif. */
    public record ExportResponse(OffsetDateTime exportedAt, UserProfile profile, List<ConsentView> consents,
                                 HealthExport health, List<DataRequestView> requests,
                                 List<AttemptView> gameAttempts, List<SurveyView> surveyResponses) {}
}
