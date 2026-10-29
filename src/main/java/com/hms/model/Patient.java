package com.hms.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "patients")
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private Integer age;

    @Column(nullable = false)
    private String gender;

    @Column(length = 15, nullable = false, unique = true)
    private String phone;

    @Column(name = "condition_desc", columnDefinition = "TEXT")
    @JsonProperty("condition_desc")
    private String conditionDesc;

    @Column(nullable = false)
    private String severity;

    @Column(name = "priority_score")
    @JsonProperty("priority_score")
    private Integer priorityScore = 0;

    @Column(columnDefinition = "varchar(255) default 'Waiting'")
    private String status = "Waiting";

    @Column(name = "guest_session_id")
    @JsonProperty("guest_session_id")
    private String guestSessionId;

    @Column(name = "admitted_at")
    @JsonProperty("admitted_at")
    private LocalDateTime admittedAt;

    @Column(name = "discharged_at")
    @JsonProperty("discharged_at")
    private LocalDateTime dischargedAt;

    public Patient() {}

    @PrePersist
    public void prePersist() {
        if (admittedAt == null) {
            admittedAt = LocalDateTime.now();
        }
        if (priorityScore == null) {
            priorityScore = 0;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getAge() {
        return age;
    }

    public void setAge(Integer age) {
        this.age = age;
    }

    public String getGender() {
        return gender;
    }

    public void setGender(String gender) {
        this.gender = gender;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getConditionDesc() {
        return conditionDesc;
    }

    public void setConditionDesc(String conditionDesc) {
        this.conditionDesc = conditionDesc;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public Integer getPriorityScore() {
        return priorityScore;
    }

    public void setPriorityScore(Integer priorityScore) {
        this.priorityScore = priorityScore;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getGuestSessionId() {
        return guestSessionId;
    }

    public void setGuestSessionId(String guestSessionId) {
        this.guestSessionId = guestSessionId;
    }

    public LocalDateTime getAdmittedAt() {
        return admittedAt;
    }

    public void setAdmittedAt(LocalDateTime admittedAt) {
        this.admittedAt = admittedAt;
    }

    public LocalDateTime getDischargedAt() {
        return dischargedAt;
    }

    public void setDischargedAt(LocalDateTime dischargedAt) {
        this.dischargedAt = dischargedAt;
    }
}