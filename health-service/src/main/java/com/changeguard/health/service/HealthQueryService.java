package com.changeguard.health.service;

import com.changeguard.health.domain.Measure;
import com.changeguard.health.domain.MeasureRepository;
import com.changeguard.health.error.NoMeasureException;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HealthQueryService {
    private final MeasureRepository repo;
    private final HealthEvaluator evaluator;
    private final int windowSeconds;

    public HealthQueryService(MeasureRepository repo, HealthEvaluator evaluator,
                              @Value("${changeguard.health.window-seconds}") int windowSeconds) {
        this.repo = repo;
        this.evaluator = evaluator;
        this.windowSeconds = windowSeconds;
    }

    /** Fenetre glissante : taux = somme erreurs / somme requetes ; latence ponderee par les requetes. */
    public Snapshot current(String serviceName) {
        Instant since = Instant.now().minusSeconds(windowSeconds);
        List<Measure> rows = repo.findByServiceNameAndRecordedAtAfter(serviceName, since);
        long requests = rows.stream().mapToLong(Measure::getRequests).sum();
        if (requests == 0) throw new NoMeasureException(serviceName);
        long errors = rows.stream().mapToLong(Measure::getErrors).sum();
        double errorRate = 100.0 * errors / requests;
        long latency = Math.round(rows.stream()
                .mapToDouble(m -> (double) m.getLatencyMs() * m.getRequests()).sum() / requests);
        return new Snapshot(evaluator.evaluate(errorRate, latency), errorRate, latency, requests, errors);
    }
}
