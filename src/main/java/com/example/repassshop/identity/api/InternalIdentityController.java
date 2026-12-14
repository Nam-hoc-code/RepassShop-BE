package com.example.repassshop.identity.api;

import com.example.repassshop.identity.service.IdentityService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

@RestController
@RequestMapping("/internal/v1/identities")
public class InternalIdentityController {
    private final IdentityService identity;
    public InternalIdentityController(IdentityService identity) { this.identity = identity; }
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/{userId}/eligibility") public IdentityDtos.EligibilityResponse eligibility(@PathVariable String userId) { return identity.eligibility(userId); }
}
