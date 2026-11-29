package com.changeguard.health.service;

import com.changeguard.health.domain.MeasureRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Supprime les mesures de plus de 10 minutes (une ligne par seconde sinon). */
@Component
public class MeasurePurger {
    private static final Logger log = LoggerFactory.getLogger(MeasurePurger.class);
    private final MeasureRepository repo;
    private final int retentionMinutes;

    public MeasurePurger(MeasureRepository repo, @Value("${changeguard.health.retention-minutes}") int retentionMinutes) {
        this.repo = repo;
        this.retentionMinutes = retentionMinutes;
    }

    @Scheduled(fixedRate = 60000)
    @Transactional
    public void purge() {
        long n = repo.deleteByRecordedAtBefore(Instant.now().minus(retentionMinutes, ChronoUnit.MINUTES));
        if (n > 0) log.info("{} anciennes mesures supprimees", n);
    }
}
