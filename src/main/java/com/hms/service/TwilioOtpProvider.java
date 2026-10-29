package com.hms.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

@Component
@Profile("!local")
@ConditionalOnProperty(name = "careflow.otp.provider", havingValue = "twilio")
public class TwilioOtpProvider implements OtpProvider {
    private final String accountSid;
    private final String fromNumber;
    private final RestClient client;

    public TwilioOtpProvider(
            @Value("${TWILIO_ACCOUNT_SID}") String accountSid,
            @Value("${TWILIO_AUTH_TOKEN}") String authToken,
            @Value("${TWILIO_FROM_NUMBER}") String fromNumber) {
        this.accountSid = accountSid;
        this.fromNumber = fromNumber;
        this.client = RestClient.builder()
                .baseUrl("https://api.twilio.com")
                .defaultHeaders(headers -> headers.setBasicAuth(accountSid, authToken))
                .build();
    }

    @Override
    public void send(String phoneNumber, String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", "+91" + phoneNumber);
        form.add("From", fromNumber);
        form.add("Body", "Your CareFlow verification code is " + code + ". It expires in 5 minutes.");
        client.post()
                .uri("/2010-04-01/Accounts/{accountSid}/Messages.json", accountSid)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .toBodilessEntity();
    }
}
