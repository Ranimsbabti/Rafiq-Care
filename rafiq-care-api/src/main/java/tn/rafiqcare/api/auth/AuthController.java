package tn.rafiqcare.api.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import tn.rafiqcare.api.auth.AuthDtos.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisterResponse register(@Valid @RequestBody RegisterRequest request) {
        return auth.register(request);
    }

    @PostMapping("/request-code")
    public CodeResponse requestCode(@Valid @RequestBody CodeRequest request) {
        return auth.requestCode(request);
    }

    @PostMapping("/verify-code")
    public TokenResponse verifyCode(@Valid @RequestBody VerifyRequest request) {
        return auth.verifyCode(request);
    }
}
