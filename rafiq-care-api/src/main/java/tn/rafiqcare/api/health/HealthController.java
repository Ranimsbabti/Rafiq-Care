package tn.rafiqcare.api.health;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.health.HealthDtos.*;
import tn.rafiqcare.api.security.AuthUser;

import java.util.List;

/** M3 : espace santé. Le user_pid vient du jeton ; le consentement est vérifié dans HealthService. */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final HealthService health;

    public HealthController(HealthService health) {
        this.health = health;
    }

    @GetMapping("/profile")
    public HealthProfileResponse profile(@AuthenticationPrincipal AuthUser user) {
        return health.getProfile(user.userPid());
    }

    @PutMapping("/profile")
    public HealthProfileResponse saveProfile(@AuthenticationPrincipal AuthUser user,
                                             @Valid @RequestBody HealthProfileRequest request) {
        return health.saveProfile(user.userPid(), request);
    }

    @PostMapping("/checkins")
    @ResponseStatus(HttpStatus.CREATED)
    public CheckinResponse addCheckin(@AuthenticationPrincipal AuthUser user,
                                      @Valid @RequestBody CheckinRequest request) {
        return health.addCheckin(user.userPid(), request);
    }

    @GetMapping("/checkins")
    public List<CheckinResponse> checkins(@AuthenticationPrincipal AuthUser user) {
        return health.listCheckins(user.userPid());
    }

    @GetMapping("/fertility")
    public FertilityResponse fertility(@AuthenticationPrincipal AuthUser user) {
        return health.fertilityContent(user.userPid());
    }
}
