package tn.rafiqcare.api.user;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.consent.ConsentRepository;
import tn.rafiqcare.api.consent.ConsentView;
import tn.rafiqcare.api.error.ApiException;
import tn.rafiqcare.api.security.AuthUser;

import java.util.List;

/**
 * "Mes données" : une utilisatrice ne voit QUE les siennes. Le user_pid vient du jeton (vérifié
 * côté serveur), jamais d'un paramètre de l'URL : impossible de lire les données d'une autre.
 */
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final UserRepository users;
    private final ConsentRepository consents;

    public MeController(UserRepository users, ConsentRepository consents) {
        this.users = users;
        this.consents = consents;
    }

    @GetMapping
    public UserProfile me(@AuthenticationPrincipal AuthUser user) {
        return users.findProfile(user.userPid()).orElseThrow(MeController::notFound);
    }

    /** M2 : modification du profil à tout moment (tranche d'âge, gouvernorat, langue préférée). */
    @PutMapping
    public UserProfile updateMe(@AuthenticationPrincipal AuthUser user, @Valid @RequestBody ProfileUpdateRequest request) {
        int updated = users.updateProfile(user.userPid(), request.ageBand(), request.governorate(),
                request.preferredLanguage());
        if (updated == 0) {
            throw notFound();
        }
        return users.findProfile(user.userPid()).orElseThrow(MeController::notFound);
    }

    @GetMapping("/consents")
    public List<ConsentView> myConsents(@AuthenticationPrincipal AuthUser user) {
        return consents.findByUser(user.userPid());
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "Compte introuvable.");
    }
}
