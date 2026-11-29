package com.changeguard.health.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "metrics", indexes = @Index(name = "idx_metrics_service_time", columnList = "service_name, recorded_at"))
public class Measure {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "service_name", nullable = false)
    private String serviceName;
    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();   // heure du SERVEUR
    private long requests;
    private long errors;
    @Column(name = "latency_ms")
    private long latencyMs;

    protected Measure() {}

    public static Measure of(String serviceName, long requests, long errors, long latencyMs) {
        Measure m = new Measure();
        m.serviceName = serviceName;
        m.requests = requests;
        m.errors = errors;
        m.latencyMs = latencyMs;
        return m;
    }

    public Long getId() { return id; }
    public String getServiceName() { return serviceName; }
    public Instant getRecordedAt() { return recordedAt; }
    public long getRequests() { return requests; }
    public long getErrors() { return errors; }
    public long getLatencyMs() { return latencyMs; }
}
