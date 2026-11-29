package com.changeguard.health.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import com.changeguard.health.v1.HealthStatus;
import com.changeguard.health.domain.Measure;
import com.changeguard.health.domain.MeasureRepository;
import com.changeguard.health.error.NoMeasureException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class HealthQueryServiceTest {
    @Mock MeasureRepository repo;
    HealthQueryService service;

    @BeforeEach
    void setUp() { service = new HealthQueryService(repo, new HealthEvaluator(10, 30, 500), 10); }

    private static Measure measure(long requests, long errors, long latency) {
        return Measure.of("demo", requests, errors, latency);
    }

    @Test
    void calcule_le_taux_sur_la_somme_des_requetes() {
        when(repo.findByServiceNameAndRecordedAtAfter(eq("demo"), any()))
                .thenReturn(List.of(measure(20, 1, 100), measure(20, 7, 100), measure(20, 6, 100)));
        Snapshot s = service.current("demo");
        assertEquals(23.3, s.errorRate(), 0.05);   // 14 erreurs sur 60 requetes
        assertEquals(HealthStatus.DEGRADE, s.status());
    }

    @Test
    void aucune_mesure_leve_NoMeasureException() {
        when(repo.findByServiceNameAndRecordedAtAfter(eq("demo"), any())).thenReturn(List.of());
        assertThrows(NoMeasureException.class, () -> service.current("demo"));
    }

    @Test
    void zero_requete_leve_NoMeasureException() {
        when(repo.findByServiceNameAndRecordedAtAfter(eq("demo"), any())).thenReturn(List.of(measure(0, 0, 100)));
        assertThrows(NoMeasureException.class, () -> service.current("demo"));
    }

    @Test
    void latence_de_500_ms_donne_DEGRADE() {
        when(repo.findByServiceNameAndRecordedAtAfter(eq("demo"), any())).thenReturn(List.of(measure(20, 0, 500)));
        assertEquals(HealthStatus.DEGRADE, service.current("demo").status());
    }

    @Test
    void latence_ponderee_par_les_requetes() {
        when(repo.findByServiceNameAndRecordedAtAfter(eq("demo"), any()))
                .thenReturn(List.of(measure(1, 0, 1000), measure(100, 0, 100)));
        assertEquals(109, service.current("demo").latencyMs());   // (1000 + 10000) / 101
    }
}
