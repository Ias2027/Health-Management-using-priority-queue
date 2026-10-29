package com.hms.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hms.model.AssistantFaq;
import com.hms.repository.AssistantFaqRepository;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FaqRetrievalEvaluationTest {
    @Test
    void measuresPrecisionAtThreeAndRecallAtThreeOnLabeledQueries() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode source = mapper.readTree(new ClassPathResource("knowledge/careflow_ai_rag_faq.json").getInputStream());
        List<AssistantFaq> approvedFaqs = new ArrayList<>();
        for (JsonNode node : source) {
            AssistantFaq faq = new AssistantFaq();
            faq.setId(node.path("id").asText()); faq.setTitle(node.path("title").asText());
            faq.setQuestion(node.path("question").asText()); faq.setAnswer(node.path("answer").asText());
            faq.setCategory(node.path("category").asText()); faq.setKeywordsJson(mapper.writeValueAsString(node.path("keywords")));
            faq.setSource(node.path("source").asText()); faq.setLanguage(node.path("language").asText());
            faq.setApproved(true); faq.setDemoContent(true); approvedFaqs.add(faq);
        }
        AssistantFaqRepository repository = mock(AssistantFaqRepository.class);
        when(repository.findByApprovedTrue()).thenReturn(approvedFaqs);
        FaqRetrievalService retrieval = new FaqRetrievalService(repository, mapper);
        JsonNode queries = mapper.readTree(new ClassPathResource("ai/rag-evaluation.json").getInputStream());
        assertTrue(queries.size() >= 30, "Evaluation must include at least 30 labeled queries");

        int relevantRetrieved = 0;
        int relevantPossible = 0;
        int positiveQueries = 0;
        int negativeCorrect = 0;
        int negativeQueries = 0;
        for (JsonNode testCase : queries) {
            String query = testCase.path("query").asText();
            Set<String> expected = new HashSet<>();
            testCase.path("expectedFaqIds").forEach(id -> expected.add(id.asText()));
            List<FaqRetrievalService.Match> results = retrieval.retrieve(query, 3);
            Set<String> returned = new HashSet<>();
            results.forEach(match -> returned.add(match.faq().getId()));
            if (expected.isEmpty()) {
                negativeQueries++;
                if (results.isEmpty()) negativeCorrect++;
            } else {
                positiveQueries++;
                relevantPossible += expected.size();
                relevantRetrieved += (int) expected.stream().filter(returned::contains).count();
            }
        }
        double recallAt3 = relevantPossible == 0 ? 0 : (double) relevantRetrieved / relevantPossible;
        double precisionAt3 = positiveQueries == 0 ? 0 : (double) relevantRetrieved / (positiveQueries * 3);
        double noMatchCorrectRate = negativeQueries == 0 ? 0 : (double) negativeCorrect / negativeQueries;
        System.out.printf(Locale.ROOT, "RAG eval: queries=%d P@3=%.3f R@3=%.3f no-match-correct=%.3f%n", queries.size(), precisionAt3, recallAt3, noMatchCorrectRate);
        assertTrue(recallAt3 >= 0.80, "Recall@3 should remain at least 0.80 for the labeled FAQ queries");
        assertTrue(noMatchCorrectRate >= 0.60, "No-match queries should usually fall below the relevance threshold");
    }
}
