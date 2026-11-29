package com.changeguard.change.client.grpc;

import com.changeguard.change.client.HealthClient;
import com.changeguard.change.client.HealthSnapshot;
import com.changeguard.change.error.DependencyUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Primary
@Profile("!mock & !mock-health")
public class ResilientHealthClient implements HealthClient {

    private final HealthGrpcClient delegate;

    public ResilientHealthClient(HealthGrpcClient delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(name = "health")
    @Retry(name = "health", fallbackMethod = "fallback")
    public HealthSnapshot getServiceHealth(String serviceName) {
        return delegate.getServiceHealth(serviceName);
    }

    // Provisoire : deleguera a ResilienceFallbacks (P4)
    private HealthSnapshot fallback(String serviceName, Throwable cause) {
        throw new DependencyUnavailableException("health-service indisponible", cause);
    }
}