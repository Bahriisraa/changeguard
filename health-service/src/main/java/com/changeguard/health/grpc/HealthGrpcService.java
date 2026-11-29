package com.changeguard.health.grpc;

import com.changeguard.health.v1.*;
import com.changeguard.health.domain.Measure;
import com.changeguard.health.domain.MeasureRepository;
import com.changeguard.health.error.NoMeasureException;
import com.changeguard.health.service.HealthQueryService;
import com.changeguard.health.service.Snapshot;
import io.grpc.Status;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

@Service
@Profile("!mock")
public class HealthGrpcService extends HealthServiceGrpc.HealthServiceImplBase {
    private final MeasureRepository repo;
    private final HealthQueryService queries;

    public HealthGrpcService(MeasureRepository repo, HealthQueryService queries) {
        this.repo = repo;
        this.queries = queries;
    }

    private static Throwable invalid(String msg) {
        return Status.INVALID_ARGUMENT.withDescription(msg).asRuntimeException();
    }

    private static Throwable dbDown() {
        return Status.UNAVAILABLE.withDescription("base de donnees inaccessible").asRuntimeException();
    }

    @Override
    public void getServiceHealth(HealthRequest req, StreamObserver<HealthResponse> out) {
        if (req.getServiceName().isBlank()) { out.onError(invalid("service_name est obligatoire")); return; }
        try {
            Snapshot s = queries.current(req.getServiceName());
            out.onNext(HealthResponse.newBuilder().setStatus(s.status())
                    .setErrorRate(s.errorRate()).setLatencyMs(s.latencyMs()).build());
            out.onCompleted();
        } catch (NoMeasureException e) {
            out.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        } catch (DataAccessException e) {
            out.onError(dbDown());
        }
    }

    @Override
    public void reportMetrics(ReportMetricsRequest r, StreamObserver<ReportMetricsResponse> out) {
        if (r.getServiceName().isBlank() || r.getRequests() < 0 || r.getErrors() < 0
                || r.getErrors() > r.getRequests() || r.getLatencyMs() < 0) {
            out.onError(invalid("mesure invalide"));
            return;
        }
        try {
            repo.save(Measure.of(r.getServiceName(), r.getRequests(), r.getErrors(), r.getLatencyMs()));
            out.onNext(ReportMetricsResponse.newBuilder().setAccepted(true).build());
            out.onCompleted();
        } catch (DataAccessException e) {
            out.onError(dbDown());
        }
    }

    @Override
    public void streamMetrics(MetricsRequest req, StreamObserver<MetricsUpdate> out) {
        ServerCallStreamObserver<MetricsUpdate> call = (ServerCallStreamObserver<MetricsUpdate>) out;
        String name = req.getServiceName();
        if (name.isBlank()) { call.onError(invalid("service_name est obligatoire")); return; }
        long interval = req.getIntervalMs() > 0 ? req.getIntervalMs() : 1000;
        try {
            send(call, name, queries.current(name));          // NOT_FOUND seulement ici, au depart
            while (!call.isCancelled()) {
                Thread.sleep(interval);
                try {
                    if (!call.isCancelled()) send(call, name, queries.current(name));
                } catch (NoMeasureException ignored) { /* rien a envoyer ce tour-ci */ }
            }
        } catch (NoMeasureException e) {
            call.onError(Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        } catch (DataAccessException e) {
            call.onError(dbDown());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void send(ServerCallStreamObserver<MetricsUpdate> call, String name, Snapshot s) {
        call.onNext(MetricsUpdate.newBuilder().setServiceName(name).setStatus(s.status())
                .setErrorRate(s.errorRate()).setLatencyMs(s.latencyMs())
                .setRequests(s.requests()).setErrors(s.errors())
                .setTimestampMs(System.currentTimeMillis()).build());
    }
}
