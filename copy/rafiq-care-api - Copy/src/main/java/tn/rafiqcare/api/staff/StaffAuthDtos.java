package tn.rafiqcare.api.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class StaffAuthDtos {

    private StaffAuthDtos() {}

    public record LoginRequest(@NotBlank @Size(max = 100) String login,
                               @NotBlank @Size(max = 200) String password) {}

    public record LoginResponse(String token, String staffId, String role, long expiresInSeconds) {}

    public record StaffMe(String staffId, String role) {}
}
