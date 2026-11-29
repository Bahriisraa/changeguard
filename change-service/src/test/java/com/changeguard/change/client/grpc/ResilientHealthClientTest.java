package com.changeguard.change.client.grpc;

import com.changeguard.change.client.ApprovalClient;
import com.changeguard.change.error.DependencyUnavailableException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ResilientHealthClientTest {

    @Autowired ResilientHealthClient client;
    @MockBean HealthGrpcClient grpc;
    @MockBean ApprovalClient approval;

    @Test
    void panneReessayeePuisIndisponible() {
        when(grpc.getServiceHealth("target-app"))
                .thenThrow(new DependencyUnavailableException("panne", null));

        assertThrows(DependencyUnavailableException.class, () -> client.getServiceHealth("target-app"));

        verify(grpc, atLeast(2)).getServiceHealth("target-app");
    }
}