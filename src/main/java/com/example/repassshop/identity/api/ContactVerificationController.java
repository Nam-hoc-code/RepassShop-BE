package com.example.repassshop.identity.api;

import com.example.repassshop.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/contact-verifications")
public class ContactVerificationController {
    private final IdentityService identity;
    public ContactVerificationController(IdentityService identity) { this.identity = identity; }
    @PostMapping("/request") public IdentityDtos.VerificationResponse request(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody IdentityDtos.VerificationRequest request) { return identity.requestVerification(jwt.getSubject(), request); }
    @PostMapping("/confirm") public IdentityDtos.VerificationResponse confirm(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody IdentityDtos.VerificationConfirmRequest request) { return identity.confirmVerification(jwt.getSubject(), request); }
}
