package com.changeguard.change.client.approval;

import com.changeguard.change.client.ApprovalClient;
import com.changeguard.change.client.ApprovalResult;
import com.changeguard.change.error.ChangeFreezeException;
import com.changeguard.change.error.DependencyUnavailableException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Primary
@Profile("!mock")
public class ResilientApprovalClient implements ApprovalClient {

    private final SoapApprovalClient delegate;

    public ResilientApprovalClient(SoapApprovalClient delegate) {
        this.delegate = delegate;
    }

    @Override
    @CircuitBreaker(name = "approval")
    @Retry(name = "approval", fallbackMethod = "fallback")
    public ApprovalResult requestApproval(Long changeId, String targetService, String requestedBy) {
        return delegate.requestApproval(changeId, targetService, requestedBy);
    }

    // Provisoire : deleguera a ResilienceFallbacks (P4)
    private ApprovalResult fallback(Long changeId, String targetService, String requestedBy, Throwable cause) {
        if (cause instanceof ChangeFreezeException freeze) {
            throw freeze;
        }
        throw new DependencyUnavailableException("approval-service indisponible", cause);
    }
}
