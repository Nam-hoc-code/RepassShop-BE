package com.example.repassshop.identity.api;

import com.example.repassshop.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/me")
public class ProfileController {
    private final IdentityService identity;
    public ProfileController(IdentityService identity) { this.identity = identity; }
    @GetMapping public IdentityDtos.UserResponse get(@AuthenticationPrincipal Jwt jwt) { return identity.profile(jwt.getSubject()); }
    @PatchMapping public IdentityDtos.UserResponse update(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody IdentityDtos.UpdateProfileRequest request) { return identity.updateProfile(jwt.getSubject(), request); }
}
