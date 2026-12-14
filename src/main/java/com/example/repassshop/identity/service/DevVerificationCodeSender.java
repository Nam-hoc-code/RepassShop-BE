package com.example.repassshop.identity.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("!prod")
public class DevVerificationCodeSender implements VerificationCodeSender {
    private static final Logger log = LoggerFactory.getLogger(DevVerificationCodeSender.class);

    @Override
    public void send(String contactType, String contactValue, String code) {
        log.info("verification code generated contactType={} contactValue={} code={}", contactType, contactValue, code);
    }
}
