package com.projet.adhesionapp.ai.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;

/** Provider calls are opt-in and limited to fixed synthetic engineering scenarios. */
@Service
public class SyntheticLlmRelay {
    public enum Scenario { EXPLAIN_SCORE, COMPARE_MODELS }
    public enum Source { OFFLINE_DEMO, PROVIDER, OFFLINE_FALLBACK, RATE_LIMITED }
    public record Result(Source source, String summary, List<String> points) {}

    private final WebClient client;
    private final ObjectMapper mapper;
    private final String key;
    private final String model;
    private final boolean enabled;
    private final Semaphore concurrent = new Semaphore(2);
    private long windowStart = System.nanoTime();
    private int calls;

    public SyntheticLlmRelay(@Qualifier("openRouterWebClient") WebClient client,
                            ObjectMapper mapper,
                            @Qualifier("openRouterApiKey") String key,
                            @Value("${openrouter.model}") String model,
                            @Value("${app.synthetic-llm.enabled:false}") boolean enabled) {
        this.client = client;
        this.mapper = mapper;
        this.key = key;
        this.model = model;
        this.enabled = enabled;
    }

    private synchronized boolean takeBudget() {
        long now = System.nanoTime();
        if (now - windowStart >= Duration.ofMinutes(1).toNanos()) {
            windowStart = now;
            calls = 0;
        }
        if (calls >= 6) return false;
        calls++;
        return true;
    }

    public Result invoke(Scenario scenario) {
        if (scenario == null) throw new IllegalArgumentException("Scenario required");
        if (!enabled) return offline(scenario, Source.OFFLINE_DEMO);
        if (key == null || key.isBlank()) return offline(scenario, Source.OFFLINE_FALLBACK);
        if (!concurrent.tryAcquire()) return offline(scenario, Source.RATE_LIMITED);
        try {
            if (!takeBudget()) return offline(scenario, Source.RATE_LIMITED);
            // Do not pass an account ID, user text, health information or conversation history.
            String prompt = switch (scenario) {
                case EXPLAIN_SCORE -> "Explain an artificial weighted sum: weights 0.6 and 0.4, values 0.8 and 0.5. This is a math exercise, not a medical assessment.";
                case COMPARE_MODELS -> "Explain why a logistic regression can outperform a random forest in a hypothetical held-out synthetic dataset. Do not invent benchmark numbers.";
            };
            var body = Map.of("model",model,"temperature",0.0,"max_tokens",350,
                "messages",List.of(
                    Map.of("role","system","content","Return only a JSON object with exactly summary (string) and points (array of 1 to 4 short strings). Explain the engineering concept only. No medical advice."),
                    Map.of("role","user","content",prompt)));
            String raw = client.post().uri("/chat/completions").bodyValue(body)
                .retrieve().bodyToMono(String.class).block(Duration.ofSeconds(10));
            if (raw == null || raw.length() > 32768) throw new IllegalArgumentException("Invalid envelope");
            JsonNode envelope = mapper.readTree(raw);
            JsonNode message = envelope.path("choices").path(0).path("message").path("content");
            if (!message.isTextual()) throw new IllegalArgumentException("Invalid content");
            return decode(message.textValue());
        } catch (Exception ex) {
            // Provider failures, credentials and response bodies are never exposed or logged.
            return offline(scenario, Source.OFFLINE_FALLBACK);
        } finally {
            concurrent.release();
        }
    }

    Result decode(String content) throws Exception {
        if (content == null || content.length() > 2000) throw new IllegalArgumentException("Invalid output length");
        JsonNode node = mapper.reader()
            .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .with(DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).readTree(content);
        if (node == null || !node.isObject() || node.size() != 2 || !validText(node.path("summary"),500))
            throw new IllegalArgumentException("Invalid output schema");
        JsonNode points = node.path("points");
        if (!points.isArray() || points.isEmpty() || points.size() > 4)
            throw new IllegalArgumentException("Invalid points");
        List<String> result = new ArrayList<>();
        for (JsonNode p : points) {
            if (!validText(p,200)) throw new IllegalArgumentException("Invalid point");
            result.add(p.textValue());
        }
        return new Result(Source.PROVIDER,node.path("summary").textValue(),List.copyOf(result));
    }

    private static boolean validText(JsonNode n, int max) {
        return n.isTextual() && !n.textValue().isBlank() && n.textValue().length() <= max;
    }

    private Result offline(Scenario s, Source source) {
        return switch (s) {
            case EXPLAIN_SCORE -> new Result(source,"A weighted sum combines components according to their assigned weights.",
                List.of("0.6 × 0.8 = 0.48", "0.4 × 0.5 = 0.20", "Sum = 0.68; this artificial number has no medical meaning."));
            case COMPARE_MODELS -> new Result(source,"Model complexity does not guarantee better generalization.",
                List.of("Use a held-out test set.", "Compare discrimination and probability error.", "Synthetic results do not establish clinical validity."));
        };
    }
}
