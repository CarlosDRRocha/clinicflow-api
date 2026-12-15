package com.dimitrimonteiro.clinicflow.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;

public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record LoginResponse(String accessToken, String tokenType, long expiresInSeconds) {}

    public record MeResponse(UUID userId, UUID tenantId, String email, String role) {
        static MeResponse from(AuthenticatedUser user) {
            return new MeResponse(user.userId(), user.tenantId(), user.email(), user.role().name());
        }
    }
}
