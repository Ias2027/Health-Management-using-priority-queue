package com.hms.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "assistant_faq")
public class AssistantFaq {
    @Id
    @Column(length = 40)
    private String id;
    @Column(nullable = false, length = 200)
    private String title;
    @Column(nullable = false, length = 1000)
    private String question;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String answer;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String keywordsJson;
    @Column(nullable = false, length = 300)
    private String source;
    @Column(nullable = false, length = 12)
    private String language;
    @Column(nullable = false)
    private boolean approved;
    @Column(nullable = false)
    private boolean demoContent;
    @Column(length = 100)
    private String approvedBy;
    private LocalDateTime approvedAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
    public String getAnswer() { return answer; }
    public void setAnswer(String answer) { this.answer = answer; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getKeywordsJson() { return keywordsJson; }
    public void setKeywordsJson(String keywordsJson) { this.keywordsJson = keywordsJson; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public boolean isApproved() { return approved; }
    public void setApproved(boolean approved) { this.approved = approved; }
    public boolean isDemoContent() { return demoContent; }
    public void setDemoContent(boolean demoContent) { this.demoContent = demoContent; }
    public String getApprovedBy() { return approvedBy; }
    public void setApprovedBy(String approvedBy) { this.approvedBy = approvedBy; }
    public LocalDateTime getApprovedAt() { return approvedAt; }
    public void setApprovedAt(LocalDateTime approvedAt) { this.approvedAt = approvedAt; }
}