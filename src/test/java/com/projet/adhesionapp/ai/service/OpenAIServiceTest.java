package com.projet.adhesionapp.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OpenAIServiceTest {
    @Test void allLegacyProviderMethodsFailClosedEvenWithConfiguredKey() {
        WebClient provider = mock(WebClient.class);
        OpenAIService service = new OpenAIService(provider, "synthetic-placeholder", new ObjectMapper());
        var invocations = List.<org.junit.jupiter.api.function.Executable>of(
            () -> service.generateCompletion("synthetic system", "synthetic prompt"),
            () -> service.generateMotivationalMessage("Fixture", "Synthetic", .5),
            () -> service.generateConversationalResponse("Fixture", "Synthetic", .5, "Text", List.of()),
            () -> service.generateRecommendations("Fixture", "Synthetic", "Synthetic", .5),
            () -> service.generateTreatmentPlan("Fixture", "Synthetic", List.of("Artificial issue"), "Synthetic"),
            () -> service.analyzeTestResults("Synthetic", List.of("overall"), List.of(1.0), List.of()),
            () -> service.detectEmotions("Fixture", "Synthetic text"),
            () -> service.analyzeFacialEmotion("Fixture", "synthetic")
        );
        for (var invocation : invocations) {
            var error = assertThrows(IllegalStateException.class, invocation);
            assertTrue(error.getMessage().contains("disabled"));
        }
        verifyNoInteractions(provider);
    }
}
