package com.changeguard.health.service;

import com.changeguard.health.v1.HealthStatus;

/** Regles CC 6.1 : EN_PANNE l'emporte sur DEGRADE, qui l'emporte sur SAIN. */
public class HealthEvaluator {
    private final double errorThreshold;
    private final double downThreshold;
    private final long latencyThresholdMs;

    public HealthEvaluator(double errorThreshold, double downThreshold, long latencyThresholdMs) {
        this.errorThreshold = errorThreshold;
        this.downThreshold = downThreshold;
        this.latencyThresholdMs = latencyThresholdMs;
    }

    public HealthStatus evaluate(double errorRatePercent, long latencyMs) {
        if (errorRatePercent >= downThreshold) return HealthStatus.EN_PANNE;                       // >= 30 %
        if (errorRatePercent >= errorThreshold || latencyMs >= latencyThresholdMs) return HealthStatus.DEGRADE; // >= 10 % ou >= 500 ms
        return HealthStatus.SAIN;
    }
}
