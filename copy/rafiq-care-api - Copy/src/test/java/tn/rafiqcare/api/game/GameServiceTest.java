package tn.rafiqcare.api.game;

import org.junit.jupiter.api.Test;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.game.GameDtos.*;
import tn.rafiqcare.api.game.GameRepository.AttemptRow;
import tn.rafiqcare.api.game.GameRepository.ModuleRow;
import tn.rafiqcare.api.game.QuizBank.Question;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GameServiceTest {

    private final GameRepository repo = mock(GameRepository.class);
    private final GameService service = new GameService(repo);
    private final UUID pid = UUID.randomUUID();
    private final UUID attempt = UUID.randomUUID();
    private final List<Question> quiz = QuizBank.forTopic("Nutrition").orElseThrow();

    private static AnswersRequest answers(List<Question> qs, boolean allCorrect) {
        List<Answer> l = new ArrayList<>();
        for (Question q : qs) {
            int right = q.correct();
            l.add(new Answer(q.id(), allCorrect ? right : (right + 1) % q.options().size()));
        }
        return new AnswersRequest(l);
    }

    private void attempt(String status, Integer pre) {
        when(repo.findAttempt(attempt, pid)).thenReturn(Optional.of(
                new AttemptRow(attempt, "GM-02", 1, pre, null, status)));
        when(repo.findActiveModule("GM-02")).thenReturn(Optional.of(
                new ModuleRow("GM-02", "Bien manger", "Nutrition")));
    }

    @Test
    void everyModuleTopicOfTheSeedHasAQuizWithValidAnswers() {
        for (String topic : List.of("Effets secondaires", "Nutrition", "Droits et aide financière",
                "Soutien psychologique", "Activité physique", "Suivi après traitement")) {
            List<Question> qs = QuizBank.forTopic(topic).orElseThrow();
            assertEquals(4, qs.size(), topic);
            for (Question q : qs) {
                assertTrue(q.correct() >= 0 && q.correct() < q.options().size(), topic + " " + q.id());
                assertFalse(q.explanation().isBlank());
            }
        }
    }

    @Test
    void startHidesTheCorrectAnswers() {
        when(repo.findActiveModule("GM-02")).thenReturn(Optional.of(new ModuleRow("GM-02", "Bien manger", "Nutrition")));
        when(repo.createAttempt(pid, "GM-02")).thenReturn(attempt);
        when(repo.findAttempt(attempt, pid)).thenReturn(Optional.of(new AttemptRow(attempt, "GM-02", 2, null, null, "Started")));
        StartResponse r = service.start(pid, "GM-02");
        assertEquals(2, r.attemptNumber());
        assertEquals(4, r.questions().size());
        assertEquals(QuestionView.class, r.questions().get(0).getClass());   // pas de champ « correct »
    }

    @Test
    void unknownOrBadModuleIsNotFound() {
        when(repo.findActiveModule("GM-99")).thenReturn(Optional.empty());
        assertEquals("MODULE_NOT_FOUND", assertThrows(ApiException.class, () -> service.start(pid, "GM-99")).code());
        assertEquals("MODULE_NOT_FOUND", assertThrows(ApiException.class, () -> service.start(pid, "x' OR 1=1")).code());
    }

    @Test
    void scoreIsComputedOnTheServer() {
        attempt("Started", null);
        when(repo.setPreScore(attempt, 50)).thenReturn(1);
        PreResult r = service.submitPre(pid, attempt.toString(), halfCorrect());
        assertEquals(50, r.preScore());
        assertEquals(2, r.correctCount());
        assertEquals(4, r.total());
    }

    private AnswersRequest halfCorrect() {
        List<Answer> l = new ArrayList<>();
        for (int i = 0; i < quiz.size(); i++) {
            Question q = quiz.get(i);
            l.add(new Answer(q.id(), i < 2 ? q.correct() : (q.correct() + 1) % q.options().size()));
        }
        return new AnswersRequest(l);
    }

    @Test
    void finishNeedsThePreQuizFirst() {
        attempt("Started", null);
        assertEquals("PRE_QUIZ_REQUIRED", assertThrows(ApiException.class,
                () -> service.finish(pid, attempt.toString(), answers(quiz, true))).code());
    }

    @Test
    void finishGivesImprovementAndExplainsEveryError() {
        attempt("Started", 50);
        when(repo.complete(attempt, 100)).thenReturn(1);
        FinishResult r = service.finish(pid, attempt.toString(), answers(quiz, true));
        assertEquals(100, r.quizScore());
        assertEquals(50, r.improvement());
        assertTrue(r.review().stream().allMatch(ReviewItem::correct));

        attempt("Started", 50);
        when(repo.complete(attempt, 0)).thenReturn(1);
        FinishResult bad = service.finish(pid, attempt.toString(), answers(quiz, false));
        assertEquals(0, bad.quizScore());
        assertTrue(bad.review().stream().noneMatch(ReviewItem::correct));
        assertTrue(bad.review().stream().allMatch(i -> !i.explanation().isBlank()));
    }

    @Test
    void aFinishedAttemptCannotBeReplayed() {
        attempt("Completed", 50);
        assertEquals("ATTEMPT_FINISHED", assertThrows(ApiException.class,
                () -> service.finish(pid, attempt.toString(), answers(quiz, true))).code());
        assertEquals("ATTEMPT_FINISHED", assertThrows(ApiException.class,
                () -> service.submitPre(pid, attempt.toString(), answers(quiz, true))).code());
    }

    @Test
    void preQuizOnlyOnce() {
        attempt("Started", 25);
        assertEquals("PRE_ALREADY_DONE", assertThrows(ApiException.class,
                () -> service.submitPre(pid, attempt.toString(), answers(quiz, true))).code());
    }

    @Test
    void incompleteDuplicateOrOutOfRangeAnswersAreRefused() {
        attempt("Started", null);
        AnswersRequest partial = new AnswersRequest(answers(quiz, true).answers().subList(0, 3));
        assertEquals("INVALID_ANSWERS", assertThrows(ApiException.class,
                () -> service.submitPre(pid, attempt.toString(), partial)).code());

        List<Answer> dup = new ArrayList<>(answers(quiz, true).answers());
        dup.set(1, dup.get(0));
        assertEquals("INVALID_ANSWERS", assertThrows(ApiException.class,
                () -> service.submitPre(pid, attempt.toString(), new AnswersRequest(dup))).code());

        List<Answer> range = new ArrayList<>(answers(quiz, true).answers());
        range.set(0, new Answer(range.get(0).questionId(), 99));
        assertEquals("INVALID_ANSWERS", assertThrows(ApiException.class,
                () -> service.submitPre(pid, attempt.toString(), new AnswersRequest(range))).code());
        verify(repo, never()).setPreScore(any(), anyInt());
    }

    @Test
    void someoneElsesAttemptIsNotFound() {
        when(repo.findAttempt(any(), any())).thenReturn(Optional.empty());
        assertEquals("ATTEMPT_NOT_FOUND", assertThrows(ApiException.class,
                () -> service.finish(pid, UUID.randomUUID().toString(), answers(quiz, true))).code());
        assertEquals("ATTEMPT_NOT_FOUND", assertThrows(ApiException.class,
                () -> service.finish(pid, "nimporte", answers(quiz, true))).code());
    }

    @Test
    void percentRounds() {
        assertEquals(75, GameService.percent(3, 4));
        assertEquals(33, GameService.percent(1, 3));
        assertEquals(0, GameService.percent(0, 0));
    }
}
