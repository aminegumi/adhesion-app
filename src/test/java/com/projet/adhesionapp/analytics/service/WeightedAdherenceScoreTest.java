package com.projet.adhesionapp.analytics.service;

import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import static org.junit.jupiter.api.Assertions.*;

class WeightedAdherenceScoreTest {
    @Test void weightsSumToOneAndExtremesAreBounded() {
        assertEquals(1.0, WeightedAdherenceScore.WEIGHTS.values().stream().mapToDouble(Double::doubleValue).sum(), 1e-12);
        Map<String,Double> values = new HashMap<>();
        WeightedAdherenceScore.WEIGHTS.keySet().forEach(k -> values.put(k,0.0));
        assertEquals(0, WeightedAdherenceScore.calculate(values),1e-12);
        values.replaceAll((k,v) -> 1.0);
        assertEquals(1, WeightedAdherenceScore.calculate(values),1e-12);
    }

    @Test void missingValuesAreNeutralAndInvalidInputsAreBounded() {
        assertEquals(.5, WeightedAdherenceScore.calculate(Map.of()),1e-12);
        assertEquals(.5, WeightedAdherenceScore.calculate(Map.of("pastBehavior", Double.NaN)),1e-12);
        assertEquals(.325, WeightedAdherenceScore.calculate(Map.of("pastBehavior",-10.0)),1e-12);
        assertEquals(.675, WeightedAdherenceScore.calculate(Map.of("pastBehavior",10.0)),1e-12);
    }

    @Test void oneThousandSyntheticCasesRespectBoundsAndMonotonicity() {
        Random random = new Random(42);
        for (int i = 0; i < 1000; i++) {
            Map<String,Double> values = new HashMap<>();
            WeightedAdherenceScore.WEIGHTS.keySet().forEach(k -> values.put(k,random.nextDouble()));
            double score = WeightedAdherenceScore.calculate(values);
            assertTrue(Double.isFinite(score) && score >= 0 && score <= 1);
            for (var entry : WeightedAdherenceScore.WEIGHTS.entrySet()) {
                Map<String,Double> improved = new HashMap<>(values);
                double previous = values.get(entry.getKey());
                improved.put(entry.getKey(),1.0);
                assertEquals(score + (1.0-previous)*entry.getValue(),
                    WeightedAdherenceScore.calculate(improved), 1e-12);
            }
        }
    }
}
