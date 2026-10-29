package com.hms.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hms.model.AssistantFaq;
import com.hms.repository.AssistantFaqRepository;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class FaqRetrievalService {
    private static final Set<String> STOP_WORDS = Set.of("the", "and", "for", "with", "how", "what", "when", "where", "why", "can", "could", "does", "do", "is", "are", "my", "me", "i", "to", "a", "an", "in", "on", "of", "it", "this", "that", "please", "tell");
    private static final double MIN_RELEVANCE = 2.0;
    private final AssistantFaqRepository repository;
    private final ObjectMapper mapper;

    public FaqRetrievalService(AssistantFaqRepository repository, ObjectMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public List<Match> retrieve(String query, int limit) {
        Set<String> queryTokens = tokens(query);
        if (queryTokens.isEmpty() || limit <= 0) return List.of();
        return repository.findByApprovedTrue().stream()
                .filter(AssistantFaq::isApproved)
                .map(faq -> new Match(faq, score(faq, queryTokens)))
                .filter(match -> match.score() >= MIN_RELEVANCE)
                .sorted(Comparator.comparingDouble(Match::score).reversed().thenComparing(match -> match.faq().getId()))
                .limit(Math.min(limit, 5)).toList();
    }

    private double score(AssistantFaq faq, Set<String> query) {
        Set<String> title = tokens(faq.getTitle());
        Set<String> question = tokens(faq.getQuestion());
        Set<String> answer = tokens(faq.getAnswer());
        Set<String> keywordTokens;
        try {
            keywordTokens = tokens(String.join(" ", mapper.readValue(faq.getKeywordsJson(), new TypeReference<List<String>>() {})));
        } catch (IOException | RuntimeException ex) {
            keywordTokens = Set.of();
        }
        final Set<String> keywords = keywordTokens;
        double score = overlap(query, title) * 3.0 + overlap(query, question) * 2.0 + overlap(query, keywords) * 3.0 + overlap(query, answer) * 0.5;
        long exactCoverage = query.stream().filter(token -> title.contains(token) || question.contains(token) || keywords.contains(token)).count();
        return exactCoverage == 0 ? 0 : score;
    }

    private long overlap(Set<String> left, Set<String> right) { return left.stream().filter(right::contains).count(); }

    private Set<String> tokens(String text) {
        String normalized = Normalizer.normalize(Objects.toString(text, ""), Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
        return Arrays.stream(normalized.split("[^a-z0-9]+"))
                .filter(token -> token.length() > 2 && !STOP_WORDS.contains(token))
                .map(token -> token.endsWith("s") && token.length() > 4 ? token.substring(0, token.length() - 1) : token)
                .collect(Collectors.toSet());
    }

    public record Match(AssistantFaq faq, double score) {}
}
