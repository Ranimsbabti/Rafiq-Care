package tn.rafiqcare.api.game;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.game.GameDtos.*;
import tn.rafiqcare.api.security.AuthUser;

import java.util.List;

/** M8 : jeu éducatif. Le user_pid vient du jeton ; une tentative n'est visible que par sa propriétaire. */
@RestController
@RequestMapping("/api/game")
public class GameController {

    private final GameService game;

    public GameController(GameService game) {
        this.game = game;
    }

    @GetMapping("/modules")
    public List<ModuleView> modules(@AuthenticationPrincipal AuthUser user) {
        return game.modules(user.userPid());
    }

    @PostMapping("/modules/{moduleId}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public StartResponse start(@AuthenticationPrincipal AuthUser user, @PathVariable String moduleId) {
        return game.start(user.userPid(), moduleId);
    }

    @PostMapping("/attempts/{attemptId}/pre")
    public PreResult pre(@AuthenticationPrincipal AuthUser user, @PathVariable String attemptId,
                         @Valid @RequestBody AnswersRequest body) {
        return game.submitPre(user.userPid(), attemptId, body);
    }

    @PostMapping("/attempts/{attemptId}/finish")
    public FinishResult finish(@AuthenticationPrincipal AuthUser user, @PathVariable String attemptId,
                               @Valid @RequestBody AnswersRequest body) {
        return game.finish(user.userPid(), attemptId, body);
    }

    @GetMapping("/progress")
    public List<AttemptView> progress(@AuthenticationPrincipal AuthUser user) {
        return game.progress(user.userPid());
    }
}
