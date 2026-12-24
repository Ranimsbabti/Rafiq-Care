package tn.rafiqcare.api.game;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public final class GameDtos {

    private GameDtos() {}

    public record ModuleView(String moduleId, String title, String topic, int attempts, Integer bestScore) {}

    /** Question sans la bonne réponse. */
    public record QuestionView(String id, String text, List<String> options) {}

    public record StartResponse(UUID attemptId, int attemptNumber, String moduleId, String title,
                                List<QuestionView> questions) {}

    public record Answer(@NotNull String questionId, @NotNull Integer choice) {}

    public record AnswersRequest(@NotEmpty @Size(max = 20) List<@Valid Answer> answers) {}

    public record PreResult(int preScore, int correctCount, int total) {}

    public record ReviewItem(String questionId, String text, List<String> options, Integer yourChoice,
                             int correctChoice, boolean correct, String explanation) {}

    public record FinishResult(int preScore, int quizScore, int improvement, List<ReviewItem> review) {}

    public record AttemptView(UUID attemptId, String moduleId, int attemptNumber, Integer preScore,
                              Integer quizScore, String status, OffsetDateTime completedAt) {}
}
