package com.example.repassshop.identity.service;

import com.example.repassshop.identity.api.ApiException;
import com.example.repassshop.identity.api.IdentityDtos;
import com.example.repassshop.identity.domain.ContactVerificationEntity;
import com.example.repassshop.identity.domain.RefreshTokenEntity;
import com.example.repassshop.identity.domain.UserEntity;
import com.example.repassshop.identity.repository.ContactVerificationRepository;
import com.example.repassshop.identity.repository.RefreshTokenRepository;
import com.example.repassshop.identity.repository.UserRepository;
import com.example.repassshop.identity.security.JwtTokenService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class IdentityService {
    private final UserRepository users;
    private final RefreshTokenRepository refreshTokens;
    private final ContactVerificationRepository verifications;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwt;
    private final VerificationCodeSender codeSender;
    private final ApplicationEventPublisher events;
    private final long refreshTtlDays;
    private final long verificationTtlMinutes;
    private final SecureRandom random = new SecureRandom();

    public IdentityService(UserRepository users, RefreshTokenRepository refreshTokens,
                           ContactVerificationRepository verifications, PasswordEncoder passwordEncoder,
                           JwtTokenService jwt, VerificationCodeSender codeSender,
                           ApplicationEventPublisher events,
                           @Value("${repass.identity.refresh-token-ttl-days:7}") long refreshTtlDays,
                           @Value("${repass.identity.verification-ttl-minutes:10}") long verificationTtlMinutes) {
        this.users = users; this.refreshTokens = refreshTokens; this.verifications = verifications;
        this.passwordEncoder = passwordEncoder; this.jwt = jwt; this.codeSender = codeSender;
        this.events = events; this.refreshTtlDays = refreshTtlDays; this.verificationTtlMinutes = verificationTtlMinutes;
    }

    public IdentityDtos.UserResponse register(IdentityDtos.RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) throw conflict("EMAIL_ALREADY_REGISTERED", "Registration could not be completed");
        UserEntity user = users.save(new UserEntity(UUID.randomUUID().toString(), email,
                passwordEncoder.encode(request.password()), request.displayName().trim()));
        events.publishEvent(new IdentityEvents.UserRegistered(user.getId()));
        return toUser(user);
    }

    public IdentityDtos.TokenResponse login(IdentityDtos.LoginRequest request) {
        UserEntity user = users.findByEmailIgnoreCase(normalizeEmail(request.email())).orElse(null);
        if (user == null || isLocked(user) || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            if (user != null && !isLocked(user)) {
                user.registerFailedLogin();
                if (user.getFailedLoginAttempts() >= 5) user.lockUntil(Instant.now().plus(15, ChronoUnit.MINUTES));
            }
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", "Invalid email or password");
        }
        user.resetFailedLogins();
        return issueTokens(user);
    }

    public IdentityDtos.TokenResponse refresh(IdentityDtos.RefreshRequest request) {
        RefreshTokenEntity old = refreshTokens.findByTokenHashForUpdate(hash(request.refreshToken())).orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid"));
        if (old.isRevoked() || old.getExpiresAt().isBefore(Instant.now()))
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid");
        old.revoke();
        UserEntity user = users.findById(old.getUserId()).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN", "Refresh token is invalid"));
        return issueTokens(user);
    }

    @Transactional(readOnly = true)
    public IdentityDtos.UserResponse profile(String userId) { return toUser(findUser(userId)); }

    public IdentityDtos.UserResponse updateProfile(String userId, IdentityDtos.UpdateProfileRequest request) {
        UserEntity user = findUser(userId); user.setDisplayName(request.displayName().trim()); user.setPhone(request.phone()); return toUser(user);
    }

    public IdentityDtos.VerificationResponse requestVerification(String userId, IdentityDtos.VerificationRequest request) {
        UserEntity user = findUser(userId);
        if (!"EMAIL".equalsIgnoreCase(request.contactType())) throw new ApiException(HttpStatus.BAD_REQUEST, "CONTACT_TYPE_NOT_SUPPORTED", "Only email verification is supported");
        String code = String.format("%06d", random.nextInt(1_000_000));
        ContactVerificationEntity verification = verifications.save(new ContactVerificationEntity(UUID.randomUUID().toString(), userId, "EMAIL", user.getEmail(), hash(code), Instant.now().plus(verificationTtlMinutes, ChronoUnit.MINUTES)));
        codeSender.send("EMAIL", user.getEmail(), code);
        return new IdentityDtos.VerificationResponse(verification.getId(), "EMAIL", "PENDING");
    }

    public IdentityDtos.VerificationResponse confirmVerification(String userId, IdentityDtos.VerificationConfirmRequest request) {
        ContactVerificationEntity verification = verifications.findById(request.verificationId()).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "VERIFICATION_NOT_FOUND", "Verification was not found"));
        if (!verification.getUserId().equals(userId) || verification.getVerifiedAt() != null || verification.getExpiresAt().isBefore(Instant.now()) || !MessageDigest.isEqual(hash(request.code()).getBytes(StandardCharsets.UTF_8), verification.getCodeHash().getBytes(StandardCharsets.UTF_8)))
            throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_CODE", "Verification code is invalid");
        verification.markVerified(); UserEntity user = findUser(userId); user.markEmailVerified(); events.publishEvent(new IdentityEvents.ContactVerified(userId, "EMAIL"));
        return new IdentityDtos.VerificationResponse(verification.getId(), "EMAIL", "VERIFIED");
    }

    @Transactional(readOnly = true)
    public IdentityDtos.EligibilityResponse eligibility(String userId) { UserEntity user = findUser(userId); return new IdentityDtos.EligibilityResponse(userId, user.isEmailVerified(), user.isEmailVerified()); }

    private IdentityDtos.TokenResponse issueTokens(UserEntity user) {
        String raw = UUID.randomUUID() + "." + UUID.randomUUID();
        refreshTokens.save(new RefreshTokenEntity(UUID.randomUUID().toString(), user.getId(), hash(raw), Instant.now().plus(refreshTtlDays, ChronoUnit.DAYS)));
        return new IdentityDtos.TokenResponse(jwt.accessToken(user), raw, jwt.accessTtlSeconds());
    }
    private UserEntity findUser(String id) { return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "User was not found")); }
    private boolean isLocked(UserEntity u) { return u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now()); }
    private static String normalizeEmail(String email) { return email.trim().toLowerCase(); }
    private static String hash(String value) { try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); } catch (Exception e) { throw new IllegalStateException(e); } }
    private static ApiException conflict(String code, String message) { return new ApiException(HttpStatus.CONFLICT, code, message); }
    private static IdentityDtos.UserResponse toUser(UserEntity u) { return new IdentityDtos.UserResponse(u.getId(), u.getEmail(), u.getDisplayName(), u.getPhone(), u.getRole().name(), u.isEmailVerified()); }
}
