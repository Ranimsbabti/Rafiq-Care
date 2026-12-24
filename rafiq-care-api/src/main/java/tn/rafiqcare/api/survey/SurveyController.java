package tn.rafiqcare.api.survey;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.security.AuthUser;
import tn.rafiqcare.api.survey.SurveyDtos.*;

import java.util.List;

/** M9 : enquête de satisfaction (consentement « Survey » requis pour répondre). */
@RestController
@RequestMapping("/api/survey")
public class SurveyController {

    private final SurveyService survey;

    public SurveyController(SurveyService survey) {
        this.survey = survey;
    }

    @GetMapping
    public SurveyInfo info(@AuthenticationPrincipal AuthUser user) {
        return survey.info(user.userPid());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SurveyView submit(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody SurveyRequest body) {
        return survey.submit(user.userPid(), body);
    }

    @GetMapping("/mine")
    public List<SurveyView> mine(@AuthenticationPrincipal AuthUser user) {
        return survey.mine(user.userPid());
    }
}
