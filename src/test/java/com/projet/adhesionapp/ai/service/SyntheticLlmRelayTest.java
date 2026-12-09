package com.projet.adhesionapp.ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class SyntheticLlmRelayTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final AtomicInteger calls = new AtomicInteger();

    private SyntheticLlmRelay relay(boolean enabled, String key, String payload) {
        WebClient client = WebClient.builder().baseUrl("https://example.invalid").exchangeFunction(request -> {
            calls.incrementAndGet();
            assertEquals("/chat/completions",request.url().getPath());
            return Mono.just(ClientResponse.create(HttpStatus.OK).header("Content-Type","application/json").body(payload).build());
        }).build();
        return new SyntheticLlmRelay(client,mapper,key,"synthetic-test-model",enabled);
    }

    private String envelope(String output) throws Exception {
        return mapper.writeValueAsString(java.util.Map.of("choices",java.util.List.of(
            java.util.Map.of("message",java.util.Map.of("content",output)))));
    }

    @Test void disabledAndMissingKeyDoNotCallProvider() {
        var scenario = SyntheticLlmRelay.Scenario.EXPLAIN_SCORE;
        assertEquals(SyntheticLlmRelay.Source.OFFLINE_DEMO,relay(false,"dummy","").invoke(scenario).source());
        assertEquals(SyntheticLlmRelay.Source.OFFLINE_FALLBACK,relay(true,"","").invoke(scenario).source());
        assertEquals(0,calls.get());
    }

    @Test void validProviderResponseIsLabeledAndParsed() throws Exception {
        var r = relay(true,"dummy",envelope("{\"summary\":\"Math exercise\",\"points\":[\"Use a weighted sum\"]}"));
        var result = r.invoke(SyntheticLlmRelay.Scenario.EXPLAIN_SCORE);
        assertEquals(SyntheticLlmRelay.Source.PROVIDER,result.source());
        assertEquals(java.util.List.of("Use a weighted sum"),result.points());
        assertEquals(1,calls.get());
    }

    @Test void malformedExtraFieldsAndTrailingTextFailClosed() throws Exception {
        for (String invalid : java.util.List.of("not json","{\"summary\":\"x\",\"points\":[]}",
            "{\"summary\":\"x\",\"points\":[\"y\"],\"extra\":1}",
            "{\"summary\":\"x\",\"points\":[1]}",
            "{\"summary\":\"x\",\"points\":[\"y\"]} {}")) {
            var r = relay(true,"dummy",envelope(invalid));
            assertEquals(SyntheticLlmRelay.Source.OFFLINE_FALLBACK,r.invoke(SyntheticLlmRelay.Scenario.COMPARE_MODELS).source());
        }
    }

    @Test void providerBudgetIsBounded() throws Exception {
        var r = relay(true,"dummy",envelope("{\"summary\":\"Math\",\"points\":[\"Test\"]}"));
        for(int i=0;i<6;i++) assertEquals(SyntheticLlmRelay.Source.PROVIDER,r.invoke(SyntheticLlmRelay.Scenario.EXPLAIN_SCORE).source());
        assertEquals(SyntheticLlmRelay.Source.RATE_LIMITED,r.invoke(SyntheticLlmRelay.Scenario.EXPLAIN_SCORE).source());
        assertEquals(6,calls.get());
    }
}
