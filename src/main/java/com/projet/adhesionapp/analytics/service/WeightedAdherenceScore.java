package com.projet.adhesionapp.analytics.service;

import java.util.Map;

/** Fixed-weight educational scoring rule, not a calibrated probability. */
final class WeightedAdherenceScore {
    private WeightedAdherenceScore() {}

    static final Map<String, Double> WEIGHTS = Map.of(
        "pastBehavior", 0.35, "mmas8", 0.20, "depression", 0.15,
        "beliefs", 0.10, "anxiety", 0.08,
        "treatmentComplexity", 0.07, "temporalPatterns", 0.05);

    static double calculate(Map<String, Double> scores) {
        double result = 0.0;
        for (var entry : WEIGHTS.entrySet()) {
            Double value = scores.get(entry.getKey());
            // Missing or non-finite data must not contribute fabricated extreme values.
            double component = value == null || !Double.isFinite(value)
                ? 0.5 : Math.max(0.0, Math.min(1.0, value));
            result += component * entry.getValue();
        }
        return Math.max(0.0, Math.min(1.0, result));
    }
}
