package tn.rafiqcare.api.game;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.game.GameDtos.*;
import tn.rafiqcare.api.game.GameRepository.AttemptRow;
import tn.rafiqcare.api.game.GameRepository.ModuleRow;
import tn.rafiqcare.api.game.QuizBank.Question;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * M8 : jeu éducatif. Une tentative = quiz avant (pre_score) → temps d'apprentissage dans l'application
 * → quiz après (quiz_score, 0 à 100). Les scores sont calculés ICI, côté serveur : l'application ne peut
 * pas se donner 100. Les bonnes réponses ne sont envoyées qu'une fois la tentative terminée.
 */
@Service
public class GameService {

    private static final Pattern MODULE_ID = Pattern.compile("^GM-[0-9]{2}$");

    private final GameRepository repo;

    public GameService(GameRepository repo) {
        this.repo = repo;
    }

    public List<ModuleView> modules(UUID userPid) {
        return repo.modulesWithProgress(userPid);
    }

    @Transactional
    public StartResponse start(UUID userPid, String moduleId) {
        ModuleRow module = moduleId != null && MODULE_ID.matcher(moduleId).matches()
                ? repo.findActiveModule(moduleId).orElse(null) : null;
        if (module == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "MODULE_NOT_FOUND", "Module introuvable.");
        }
        List<Question> questions = QuizBank.forTopic(module.topic()).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "QUIZ_NOT_AVAILABLE", "Pas encore de quiz pour ce module."));
        UUID attemptId = repo.createAttempt(userPid, moduleId);
        int number = repo.findAttempt(attemptId, userPid).map(AttemptRow::attemptNumber).orElse(1);
        return new StartResponse(attemptId, number, moduleId, module.title(), views(questions));
    }

    @Transactional
    public PreResult submitPre(UUID userPid, String attemptId, AnswersRequest request) {
        AttemptRow a = ownedAttempt(userPid, attemptId);
        if (!"Started".equals(a.status())) {
            throw conflict("ATTEMPT_FINISHED", "Cette tentative est terminée.");
        }
        if (a.preScore() != null) {
            throw conflict("PRE_ALREADY_DONE", "Le quiz avant est déjà fait.");
        }
        List<Question> questions = questionsOf(a);
        int correct = countCorrect(questions, request);
        int score = percent(correct, questions.size());
        if (repo.setPreScore(a.attemptId(), score) == 0) {
            throw conflict("PRE_ALREADY_DONE", "Le quiz avant est déjà fait.");
        }
        return new PreResult(score, correct, questions.size());
    }

    @Transactional
    public FinishResult finish(UUID userPid, String attemptId, AnswersRequest request) {
        AttemptRow a = ownedAttempt(userPid, attemptId);
        if (!"Started".equals(a.status())) {
            throw conflict("ATTEMPT_FINISHED", "Cette tentative est terminée.");
        }
        if (a.preScore() == null) {
            throw conflict("PRE_QUIZ_REQUIRED", "Faites d'abord le quiz avant.");
        }
        List<Question> questions = questionsOf(a);
        Map<String, Integer> given = answersById(questions, request);
        int correct = 0;
        List<ReviewItem> review = new ArrayList<>();
        for (Question q : questions) {
            int choice = given.get(q.id());
            boolean ok = choice == q.correct();
            if (ok) {
                correct++;
            }
            review.add(new ReviewItem(q.id(), q.text(), q.options(), choice, q.correct(), ok, q.explanation()));
        }
        int score = percent(correct, questions.size());
        if (repo.complete(a.attemptId(), score) == 0) {
            throw conflict("ATTEMPT_FINISHED", "Cette tentative est terminée.");
        }
        return new FinishResult(a.preScore(), score, score - a.preScore(), review);
    }

    public List<AttemptView> progress(UUID userPid) {
        return repo.attemptsOf(userPid);
    }

    // ------------------------------------------------------------------ outils

    static int percent(int correct, int total) {
        return total == 0 ? 0 : (int) Math.round(100.0 * correct / total);
    }

    static int countCorrect(List<Question> questions, AnswersRequest request) {
        Map<String, Integer> given = answersById(questions, request);
        int n = 0;
        for (Question q : questions) {
            if (given.get(q.id()) == q.correct()) {
                n++;
            }
        }
        return n;
    }

    /** Toutes les questions doivent être répondues, une fois chacune, avec un choix qui existe. */
    static Map<String, Integer> answersById(List<Question> questions, AnswersRequest request) {
        Map<String, Integer> given = new HashMap<>();
        for (Answer a : request.answers()) {
            if (given.put(a.questionId(), a.choice()) != null) {
                throw invalid();
            }
        }
        if (given.size() != questions.size()) {
            throw invalid();
        }
        for (Question q : questions) {
            Integer c = given.get(q.id());
            if (c == null || c < 0 || c >= q.options().size()) {
                throw invalid();
            }
        }
        return given;
    }

    private List<Question> questionsOf(AttemptRow a) {
        String topic = repo.findActiveModule(a.moduleId()).map(ModuleRow::topic).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "MODULE_NOT_FOUND", "Module introuvable."));
        return QuizBank.forTopic(topic).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "QUIZ_NOT_AVAILABLE", "Pas encore de quiz pour ce module."));
    }

    private AttemptRow ownedAttempt(UUID userPid, String attemptId) {
        UUID id;
        try {
            id = UUID.fromString(attemptId);
        } catch (IllegalArgumentException e) {
            throw notFound();
        }
        return repo.findAttempt(id, userPid).orElseThrow(GameService::notFound);
    }

    private static List<QuestionView> views(List<Question> questions) {
        return questions.stream().map(q -> new QuestionView(q.id(), q.text(), q.options())).toList();
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "ATTEMPT_NOT_FOUND", "Tentative introuvable.");
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ANSWERS",
                "Répondez à chaque question une seule fois, avec un choix valide.");
    }

    private static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }
}
