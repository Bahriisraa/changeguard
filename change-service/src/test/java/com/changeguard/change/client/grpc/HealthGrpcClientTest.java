package com.changeguard.change.client.grpc;

import com.changeguard.change.client.HealthSnapshot;
import com.changeguard.change.client.HealthState;
import com.changeguard.change.error.DependencyUnavailableException;
import com.changeguard.health.v1.HealthRequest;
import com.changeguard.health.v1.HealthResponse;
import com.changeguard.health.v1.HealthServiceGrpc;
import com.changeguard.health.v1.HealthStatus;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HealthGrpcClientTest {

    private Server server;
    private HealthGrpcClient client;

    private void start(Consumer<StreamObserver<HealthResponse>> answer, long deadlineMs) throws IOException {
        server = ServerBuilder.forPort(0).addService(new HealthServiceGrpc.HealthServiceImplBase() {
            @Override
            public void getServiceHealth(HealthRequest request, StreamObserver<HealthResponse> observer) {
                answer.accept(observer);
            }
        }).build().start();
        client = new HealthGrpcClient("localhost", server.getPort(), deadlineMs);
    }

    @AfterEach
    void stop() {
        if (client != null) client.close();
        if (server != null) server.shutdownNow();
    }

    @Test
    void reponseSaine() throws IOException {
        start(o -> {
            o.onNext(HealthResponse.newBuilder()
                    .setStatus(HealthStatus.SAIN).setErrorRate(1.5).setLatencyMs(120).build());
            o.onCompleted();
        }, 5000);

        assertEquals(new HealthSnapshot(HealthState.SAIN, 1.5, 120), client.getServiceHealth("target-app"));
    }

    @Test
    void aucuneMesureDonneDegrade() throws IOException {
        start(o -> o.onError(Status.NOT_FOUND.asRuntimeException()), 5000);

        assertEquals(HealthState.DEGRADE, client.getServiceHealth("inconnu").state());
    }

    @Test
    void serviceTropLent() throws IOException {
        start(o -> { }, 300);

        assertThrows(DependencyUnavailableException.class, () -> client.getServiceHealth("target-app"));
    }

    @Test
    void serviceArrete() throws Exception {
        start(o -> { }, 2000);
        server.shutdownNow().awaitTermination();

        assertThrows(DependencyUnavailableException.class, () -> client.getServiceHealth("target-app"));
    }
}