package com.hms.service;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("local")
public class LocalMockOtpProvider implements OtpProvider {
    @Override
    public void send(String phoneNumber, String code) {
        // Local-only mock: the caller may return the code to the local UI.
        // Never write OTPs or phone numbers to logs.
    }

    @Override
    public boolean isLocalDevelopmentMock() { return true; }
}
