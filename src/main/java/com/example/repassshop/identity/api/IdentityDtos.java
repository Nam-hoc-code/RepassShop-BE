package com.example.repassshop.identity.api;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class IdentityDtos {
    private IdentityDtos() { }

    public record RegisterRequest(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 12, max = 128) String password,
            @NotBlank @Size(max = 120) String displayName) { }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) { }
    public record RefreshRequest(@NotBlank String refreshToken) { }
    public record UpdateProfileRequest(@NotBlank @Size(max = 120) String displayName, @Size(max = 30) String phone) { }
    public record VerificationRequest(@NotBlank String contactType) { }
    public record VerificationConfirmRequest(@NotBlank String verificationId, @NotBlank @Size(min = 6, max = 6) String code) { }

    public record UserResponse(String id, String email, String displayName, String phone, String role, boolean emailVerified) { }
    public record TokenResponse(String accessToken, String refreshToken, long expiresInSeconds) { }
    public record VerificationResponse(String verificationId, String contactType, String status) { }
    public record EligibilityResponse(String userId, boolean eligible, boolean emailVerified) { }
}
