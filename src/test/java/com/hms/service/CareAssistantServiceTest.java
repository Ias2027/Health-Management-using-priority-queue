package com.hms.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hms.model.AssistantFaq;
import com.hms.repository.AssistantFaqRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CareAssistantServiceTest {
    private AssistantFaqRepository repository;
    private FaqRetrievalService retrieval;
    private CareAssistantService service;

    @BeforeEach
    void setUp() {
        repository = mock(AssistantFaqRepository.class);
        retrieval = new FaqRetrievalService(repository, new ObjectMapper());
        service = new CareAssistantService(RestClient.builder(), retrieval, new ObjectMapper(), "", "", "https://invalid.local/v1");
    }

    @Test
    void retrievesRelevantApprovedFaqAndReturnsCitation() {
        when(repository.findByApprovedTrue()).thenReturn(List.of(faq("CFFAQ001", "How do I book an appointment?", "Book in the booking page.", true)));
        CareAssistantService.Answer result = service.answer("How can I book an appointment?");
        assertTrue(result.grounded());
        assertTrue(result.answer().contains("booking page"));
        assertEquals("CFFAQ001", result.sources().get(0).id());
    }

    @Test
    void unapprovedFaqIsNeverUsedEvenIfRepositoryReturnsIt() {
        when(repository.findByApprovedTrue()).thenReturn(List.of(faq("CFFAQ002", "How do I book an appointment?", "Unapproved text", false)));
        CareAssistantService.Answer result = service.answer("How can I book an appointment?");
        assertFalse(result.grounded());
        assertTrue(result.sources().isEmpty());
        assertTrue(result.answer().contains("couldn't find"));
    }

    @Test
    void irrelevantQuestionUsesSafeFallback() {
        when(repository.findByApprovedTrue()).thenReturn(List.of(faq("CFFAQ001", "How do I book an appointment?", "Book in the booking page.", true)));
        CareAssistantService.Answer result = service.answer("Tell me about a xylophonic telescope");
        assertFalse(result.grounded());
        assertTrue(result.sources().isEmpty());
    }

    @Test
    void conflictingRetrievedEntriesReturnSafeFallbackAndCiteBothSources() {
        AssistantFaq first = faq("CFFAQ001", "How do I cancel an appointment?", "A booking can be cancelled online.", true);
        AssistantFaq second = faq("CFFAQ004", "How do I cancel an appointment?", "Cancellation requires contacting clinic staff.", true);
        when(repository.findByApprovedTrue()).thenReturn(List.of(first, second));
        CareAssistantService.Answer result = service.answer("How do I cancel an appointment?");
        assertEquals(2, result.sources().size());
        assertFalse(result.grounded());
        assertTrue(result.answer().contains("entries conflict"));
    }

    @Test
    void symptomAssessmentIsRefusedBeforeRetrieval() {
        CareAssistantService.Answer result = service.answer("I have chest pain, what is wrong?");
        assertTrue(result.answer().contains("can't assess symptoms"));
        verifyNoInteractions(repository);
    }

    @Test
    void symptomBookingRequestGetsBookingHelpWithoutSendingSymptomsToLlm() {
        CareAssistantService.Answer result = service.answer("I have a cough and want to book an appointment");
        assertTrue(result.answer().contains("prepare an appointment request"));
        assertTrue(result.sources().isEmpty());
        verifyNoInteractions(repository);
    }

    private AssistantFaq faq(String id, String question, String answer, boolean approved) {
        AssistantFaq faq = new AssistantFaq();
        faq.setId(id); faq.setTitle(question); faq.setQuestion(question); faq.setAnswer(answer);
        faq.setCategory("appointments"); faq.setKeywordsJson("[\"booking\",\"appointment\",\"cancel\"]");
        faq.setSource("Synthetic test FAQ"); faq.setLanguage("en"); faq.setApproved(approved); faq.setDemoContent(true);
        return faq;
    }
}
