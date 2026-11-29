package com.changeguard.target;

import com.changeguard.health.v1.HealthServiceGrpc;
import com.changeguard.health.v1.ReportMetricsRequest;
import io.grpc.StatusRuntimeException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Envoie ReportMetrics chaque seconde avec une deadline ; un echec est tolere (la seconde suivante = retry). */
@Component
public class MetricsReporter {
    private static final Logger log = LoggerFactory.getLogger(MetricsReporter.class);
    private final TrafficSimulator simulator;
    private final HealthServiceGrpc.HealthServiceBlockingStub stub;
    private final String serviceName;
    private final long deadlineMs;

    public MetricsReporter(TrafficSimulator simulator, HealthServiceGrpc.HealthServiceBlockingStub stub,
                           @Value("${changeguard.target.service-name}") String serviceName,
                           @Value("${changeguard.health.report-deadline-ms}") long deadlineMs) {
        this.simulator = simulator;
        this.stub = stub;
        this.serviceName = serviceName;
        this.deadlineMs = deadlineMs;
    }

    @Scheduled(fixedRate = 1000)
    public void report() {
        Sample s = simulator.nextSecond();
        try {
            stub.withDeadlineAfter(deadlineMs, TimeUnit.MILLISECONDS).reportMetrics(
                    ReportMetricsRequest.newBuilder().setServiceName(serviceName)
                            .setRequests(s.requests()).setErrors(s.errors()).setLatencyMs(s.avgLatencyMs()).build());
        } catch (StatusRuntimeException e) {
            log.warn("ReportMetrics a echoue : {}", e.getStatus().getCode());   // pas de stack trace
        }
    }
}
