package com.hms.service;

public interface OtpProvider {
    void send(String phoneNumber, String code);

    default boolean isLocalDevelopmentMock() { return false; }
}
