package com.changeguard.target;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

import com.changeguard.health.v1.HealthServiceGrpc;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.Test;

class MetricsReporterTest {
    @Test
    void un_echec_grpc_ne_fait_pas_planter_le_reporter() {
        HealthServiceGrpc.HealthServiceBlockingStub stub = mock(HealthServiceGrpc.HealthServiceBlockingStub.class);
        when(stub.withDeadlineAfter(anyLong(), any())).thenReturn(stub);
        when(stub.reportMetrics(any())).thenThrow(new StatusRuntimeException(Status.UNAVAILABLE));
        MetricsReporter reporter = new MetricsReporter(new TrafficSimulator(false, 50, 20), stub, "target-app", 500);
        assertDoesNotThrow(reporter::report);
    }
}
