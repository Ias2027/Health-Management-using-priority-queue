package com.hms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class SendOtpRequest {
    @NotBlank @Size(max = 100) private String name;
    @NotBlank @Pattern(regexp = "[6-9]\\d{9}", message = "Enter a valid 10-digit Indian mobile number") private String phone;
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
}