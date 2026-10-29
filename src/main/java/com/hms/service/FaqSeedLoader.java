package com.hms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hms.model.AssistantFaq;
import com.hms.repository.AssistantFaqRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.*;
import java.time.LocalDateTime;

@Component
public class FaqSeedLoader implements ApplicationRunner {
    private final AssistantFaqRepository repository;
    private final ObjectMapper mapper;
    private final Environment environment;
    private final boolean demoApprovalEnabled;

    public FaqSeedLoader(AssistantFaqRepository repository, ObjectMapper mapper, Environment environment,
                         @Value("${careflow.ai.demo-approval-enabled:false}") boolean demoApprovalEnabled) {
        this.repository = repository;
        this.mapper = mapper;
        this.environment = environment;
        this.demoApprovalEnabled = demoApprovalEnabled;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws IOException {
        SeedFaq[] records;
        try (var input = new ClassPathResource("knowledge/careflow_ai_rag_faq.json").getInputStream()) {
            records = mapper.readValue(input, SeedFaq[].class);
        }
        Set<String> ids = new HashSet<>();
        for (SeedFaq record : records) {
            validate(record);
            if (!ids.add(record.id())) throw new IllegalStateException("Duplicate FAQ ID in seed data: " + record.id());
        }
        boolean localDemoApproval = demoApprovalEnabled && Arrays.asList(environment.getActiveProfiles()).contains("local");
        for (SeedFaq record : records) {
            if (repository.existsById(record.id())) continue; // Never overwrite editorial approval on restart.
            AssistantFaq entity = new AssistantFaq();
            entity.setId(record.id());
            entity.setTitle(record.title().trim());
            entity.setQuestion(record.question().trim());
            entity.setAnswer(record.answer().trim());
            entity.setCategory(record.category().trim());
            entity.setKeywordsJson(mapper.writeValueAsString(record.keywords()));
            entity.setSource(record.source().trim());
            entity.setLanguage(record.language().trim());
            entity.setDemoContent(true);
            // Approval metadata from an import file is never production authorization.
            entity.setApproved(localDemoApproval);
            if (localDemoApproval) {
                entity.setApprovedBy("local-demo-seed");
                entity.setApprovedAt(LocalDateTime.now());
            }
            repository.save(entity);
        }
    }

    private void validate(SeedFaq faq) {
        if (faq == null || blank(faq.id()) || blank(faq.title()) || blank(faq.question()) || blank(faq.answer())
                || blank(faq.category()) || blank(faq.source()) || blank(faq.language()) || faq.keywords() == null
                || faq.keywords().isEmpty() || faq.keywords().stream().anyMatch(FaqSeedLoader::blank)
                || faq.approved() == null) {
            throw new IllegalStateException("FAQ seed record is missing a required field");
        }
        if (faq.id().length() > 40 || faq.title().length() > 200 || faq.question().length() > 1000
                || faq.category().length() > 80 || faq.source().length() > 300 || faq.language().length() > 12) {
            throw new IllegalStateException("FAQ seed record exceeds the configured field limits: " + faq.id());
        }
    }

    private static boolean blank(String value) { return value == null || value.isBlank(); }

    private record SeedFaq(String id, String title, String question, String answer, String category,
                           List<String> keywords, String source, String language, Boolean approved) {}
}
