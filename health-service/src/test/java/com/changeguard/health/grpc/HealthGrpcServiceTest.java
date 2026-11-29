package com.changeguard.health.grpc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import com.changeguard.health.v1.*;
import com.changeguard.health.domain.MeasureRepository;
import com.changeguard.health.error.NoMeasureException;
import com.changeguard.health.service.HealthQueryService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;

@SuppressWarnings("unchecked")
class HealthGrpcServiceTest {
    private final MeasureRepository repo = mock(MeasureRepository.class);
    private final HealthQueryService queries = mock(HealthQueryService.class);
    private final HealthGrpcService service = new HealthGrpcService(repo, queries);

    private Status.Code codeOf(StreamObserver<?> out) {
        ArgumentCaptor<Throwable> c = ArgumentCaptor.forClass(Throwable.class);
        verify(out).onError(c.capture());
        return Status.fromThrowable(c.getValue()).getCode();
    }

    @Test
    void service_name_vide_donne_INVALID_ARGUMENT() {
        StreamObserver<HealthResponse> out = mock(StreamObserver.class);
        service.getServiceHealth(HealthRequest.newBuilder().build(), out);
        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(out));
    }

    @Test
    void erreurs_superieures_aux_requetes_donne_INVALID_ARGUMENT() {
        StreamObserver<ReportMetricsResponse> out = mock(StreamObserver.class);
        service.reportMetrics(ReportMetricsRequest.newBuilder().setServiceName("x").setRequests(5).setErrors(6).build(), out);
        assertEquals(Status.Code.INVALID_ARGUMENT, codeOf(out));
    }

    @Test
    void base_inaccessible_donne_UNAVAILABLE() {
        when(queries.current(anyString())).thenThrow(new DataAccessResourceFailureException("down"));
        StreamObserver<HealthResponse> out = mock(StreamObserver.class);
        service.getServiceHealth(HealthRequest.newBuilder().setServiceName("x").build(), out);
        assertEquals(Status.Code.UNAVAILABLE, codeOf(out));
    }

    @Test
    void sans_mesure_donne_NOT_FOUND() {
        when(queries.current(anyString())).thenThrow(new NoMeasureException("x"));
        StreamObserver<HealthResponse> out = mock(StreamObserver.class);
        service.getServiceHealth(HealthRequest.newBuilder().setServiceName("x").build(), out);
        assertEquals(Status.Code.NOT_FOUND, codeOf(out));
    }
}
