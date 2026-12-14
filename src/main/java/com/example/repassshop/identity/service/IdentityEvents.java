package com.example.repassshop.identity.service;

public final class IdentityEvents {
    private IdentityEvents() { }
    public record UserRegistered(String userId) { }
    public record ContactVerified(String userId, String contactType) { }
}
