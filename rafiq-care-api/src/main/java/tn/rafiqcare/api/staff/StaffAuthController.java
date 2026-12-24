package tn.rafiqcare.api.staff;

import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tn.rafiqcare.api.security.StaffUser;
import tn.rafiqcare.api.staff.StaffAuthDtos.*;

/** B1 : connexion du personnel (route publique) et « qui suis-je ». */
@RestController
@RequestMapping("/api/staff")
public class StaffAuthController {

    private final StaffAuthService auth;

    public StaffAuthController(StaffAuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/auth/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request.login(), request.password());
    }

    @GetMapping("/me")
    public StaffMe me(@AuthenticationPrincipal StaffUser staff) {
        return new StaffMe(staff.staffId(), staff.role());
    }
}
