package com.hms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class VerifyOtpRequest {
    @NotBlank @Size(max = 100) private String name;
    @NotBlank @Pattern(regexp = "[6-9]\\d{9}") private String phone;
    @NotBlank @Pattern(regexp = "\\d{6}") private String otp;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }
}