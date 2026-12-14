package com.example.repassshop.identity.security;

import com.example.repassshop.identity.domain.UserEntity;
import com.example.repassshop.identity.domain.UserRole;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.OctetSequenceKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;

public class JwtTokenService {
    private final JwtEncoder encoder;
    private final long accessTtlSeconds;

    public JwtTokenService(
            @Value("${repass.identity.jwt-secret:change-me-in-production-change-me-in-production}") String secret,
            @Value("${repass.identity.access-token-ttl-seconds:900}") long accessTtlSeconds,
            Environment environment) {
        if (environment.matchesProfiles("prod") && secret.startsWith("change-me")) {
            throw new IllegalStateException("JWT_SECRET must be configured in production");
        }
        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        var jwk = new OctetSequenceKey.Builder(key).keyID("repass-identity").build();
        this.encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(jwk)));
        this.accessTtlSeconds = accessTtlSeconds;
    }

    public String accessToken(UserEntity user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("repass-identity")
                .issuedAt(now)
                .expiresAt(now.plus(accessTtlSeconds, ChronoUnit.SECONDS))
                .subject(user.getId())
                .claim("email", user.getEmail())
                .claim("roles", List.of(user.getRole().name()))
                .id(UUID.randomUUID().toString())
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    public long accessTtlSeconds() { return accessTtlSeconds; }
}
