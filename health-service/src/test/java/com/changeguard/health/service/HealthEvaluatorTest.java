package com.changeguard.health.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.changeguard.health.v1.HealthStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class HealthEvaluatorTest {
    private final HealthEvaluator evaluator = new HealthEvaluator(10.0, 30.0, 500);

    @ParameterizedTest
    @CsvSource({"0,100,SAIN", "9.99,499,SAIN", "10,100,DEGRADE", "29.99,100,DEGRADE",
                "5,500,DEGRADE", "30,100,EN_PANNE", "50,900,EN_PANNE", "35,600,EN_PANNE"})
    void evaluate(double errorRate, long latencyMs, HealthStatus expected) {
        assertEquals(expected, evaluator.evaluate(errorRate, latencyMs));
    }
}
