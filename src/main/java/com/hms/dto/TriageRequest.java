package com.hms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class TriageRequest {
    @NotBlank
    @Pattern(regexp = "Critical|High|Medium|Low", message = "Severity must be Critical, High, Medium, or Low")
    private String severity;

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
}