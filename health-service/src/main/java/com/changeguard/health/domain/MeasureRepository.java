package com.changeguard.health.domain;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureRepository extends JpaRepository<Measure, Long> {
    List<Measure> findByServiceNameAndRecordedAtAfter(String serviceName, Instant since);

    long deleteByRecordedAtBefore(Instant limit);   // appelee dans une methode @Transactional
}
