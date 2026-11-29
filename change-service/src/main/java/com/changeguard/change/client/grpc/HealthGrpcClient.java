package com.changeguard.change.client.grpc;

import com.changeguard.change.client.HealthClient;
import com.changeguard.change.client.HealthSnapshot;
import com.changeguard.change.client.HealthState;
import com.changeguard.change.error.DependencyUnavailableException;
import com.changeguard.health.v1.HealthRequest;
import com.changeguard.health.v1.HealthResponse;
import com.changeguard.health.v1.HealthServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@Profile("!mock & !mock-health")
public class HealthGrpcClient implements HealthClient {

    private final ManagedChannel channel;
    private final HealthServiceGrpc.HealthServiceBlockingStub stub;
    private final long deadlineMs;

    public HealthGrpcClient(@Value("${HEALTH_GRPC_HOST:localhost}") String host,
                            @Value("${HEALTH_GRPC_PORT:9090}") int port,
                            @Value("${HEALTH_GRPC_DEADLINE_MS:2000}") long deadlineMs) {
        this.channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        this.stub = HealthServiceGrpc.newBlockingStub(channel);
        this.deadlineMs = deadlineMs;
    }

    @Override
    public HealthSnapshot getServiceHealth(String serviceName) {
        HealthRequest request = HealthRequest.newBuilder().setServiceName(serviceName).build();
        HealthResponse response;
        try {
            response = stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS).getServiceHealth(request);
        } catch (StatusRuntimeException e) {
            if (e.getStatus().getCode() == Status.Code.NOT_FOUND) {
                // aucune mesure : pas de donnee fiable, donc PAUSED, sans compter comme une panne
                return new HealthSnapshot(HealthState.DEGRADE, 0, 0);
            }
            throw new DependencyUnavailableException(
                    "health-service indisponible (" + e.getStatus().getCode() + ")", e);
        }
        HealthState state = switch (response.getStatus()) {
            case SAIN -> HealthState.SAIN;
            case DEGRADE -> HealthState.DEGRADE;
            case EN_PANNE -> HealthState.EN_PANNE;
            default -> throw new DependencyUnavailableException("health-service : statut inconnu", null);
        };
        return new HealthSnapshot(state, response.getErrorRate(), response.getLatencyMs());
    }

    @PreDestroy
    public void close() {
        channel.shutdownNow();
    }
}