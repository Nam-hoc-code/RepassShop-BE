package com.example.repassshop.identity.service;

public interface VerificationCodeSender {
    void send(String contactType, String contactValue, String code);
}
