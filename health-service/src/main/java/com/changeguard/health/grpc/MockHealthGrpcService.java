package com.changeguard.health.grpc;

import com.changeguard.health.v1.*;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Serveur simule (SPRING_PROFILES_ACTIVE=mock) : le NOM du service demande choisit la reponse. */
@Service
@Profile("mock")
public class MockHealthGrpcService extends HealthServiceGrpc.HealthServiceImplBase {

    @Override
    public void getServiceHealth(HealthRequest req, StreamObserver<HealthResponse> out) {
        String name = req.getServiceName().toLowerCase();
        if (name.isBlank()) {
            out.onError(Status.INVALID_ARGUMENT.withDescription("service_name vide").asRuntimeException());
            return;
        }
        if (name.contains("inconnu")) {
            out.onError(Status.NOT_FOUND.withDescription("service inconnu").asRuntimeException());
            return;
        }
        if (name.contains("lent")) sleepMs(5000);   // pour tester la deadline de P1
        HealthStatus status = name.contains("panne") ? HealthStatus.EN_PANNE
                : name.contains("degrade") ? HealthStatus.DEGRADE : HealthStatus.SAIN;
        double errors = status == HealthStatus.EN_PANNE ? 50.0 : status == HealthStatus.DEGRADE ? 20.0 : 1.0;
        out.onNext(HealthResponse.newBuilder().setStatus(status).setErrorRate(errors).setLatencyMs(120).build());
        out.onCompleted();
    }

    @Override
    public void reportMetrics(ReportMetricsRequest r, StreamObserver<ReportMetricsResponse> out) {
        out.onNext(ReportMetricsResponse.newBuilder().setAccepted(true).build());
        out.onCompleted();
    }

    @Override
    public void streamMetrics(MetricsRequest req, StreamObserver<MetricsUpdate> out) {
        for (int i = 0; i < 3; i++) {
            out.onNext(MetricsUpdate.newBuilder().setServiceName(req.getServiceName()).setStatus(HealthStatus.SAIN)
                    .setErrorRate(1.0).setLatencyMs(120).setRequests(20).setErrors(0)
                    .setTimestampMs(System.currentTimeMillis()).build());
            sleepMs(1000);
        }
        out.onCompleted();
    }

    private static void sleepMs(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
    }
}
