package com.changeguard.health.config;

import com.changeguard.health.service.HealthEvaluator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class HealthConfig {
    @Bean
    HealthEvaluator healthEvaluator(@Value("${changeguard.health.error-threshold}") double error,
                                    @Value("${changeguard.health.down-error-threshold}") double down,
                                    @Value("${changeguard.health.latency-threshold-ms}") long latency) {
        return new HealthEvaluator(error, down, latency);
    }
}
