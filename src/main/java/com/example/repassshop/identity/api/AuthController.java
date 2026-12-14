package com.example.repassshop.identity.api;

import com.example.repassshop.identity.service.IdentityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final IdentityService identity;
    public AuthController(IdentityService identity) { this.identity = identity; }
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public IdentityDtos.UserResponse register(@Valid @RequestBody IdentityDtos.RegisterRequest request) { return identity.register(request); }
    @PostMapping("/login") public IdentityDtos.TokenResponse login(@Valid @RequestBody IdentityDtos.LoginRequest request) { return identity.login(request); }
    @PostMapping("/refresh") public IdentityDtos.TokenResponse refresh(@Valid @RequestBody IdentityDtos.RefreshRequest request) { return identity.refresh(request); }
}
