package com.changeguard.change.client.grpc;

import com.changeguard.change.client.ApprovalClient;
import com.changeguard.change.client.ApprovalResult;
import com.changeguard.change.error.DependencyUnavailableException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "resilience4j.retry.instances.health.max-attempts=3",
        "resilience4j.retry.instances.health.wait-duration=10ms",
        "resilience4j.circuitbreaker.instances.health.sliding-window-size=4",
        "resilience4j.circuitbreaker.instances.health.minimum-number-of-calls=4",
        "resilience4j.circuitbreaker.instances.health.failure-rate-threshold=50",
        "resilience4j.circuitbreaker.instances.health.wait-duration-in-open-state=60s"
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResilienceHealthTest {

    @Autowired ResilientHealthClient client;
    @Autowired CircuitBreakerRegistry registry;
    @Autowired MockMvc mvc;
    @MockBean HealthGrpcClient grpc;
    @MockBean ApprovalClient approval;

    @BeforeEach
    void fermerLeCircuit() {
        registry.circuitBreaker("health").reset();
        when(grpc.getServiceHealth(anyString())).thenThrow(new IllegalStateException("panne"));
    }

    @Test
    void leRepliTransformeLaPanneApresTroisEssais() {
        assertThrows(DependencyUnavailableException.class, () -> client.getServiceHealth("target-app"));

        verify(grpc, times(3)).getServiceHealth("target-app");
    }

    @Test
    void leCircuitSOuvreEtNAppellePlusLeService() {
        for (int i = 0; i < 3; i++) {
            assertThrows(DependencyUnavailableException.class, () -> client.getServiceHealth("target-app"));
        }

        assertEquals(CircuitBreaker.State.OPEN, registry.circuitBreaker("health").getState());
        verify(grpc, times(4)).getServiceHealth("target-app");
    }

    @Test
    void deploiementSansSanteRend503EtMetEnPause() throws Exception {
        when(approval.requestApproval(anyLong(), anyString(), anyString()))
                .thenReturn(new ApprovalResult(true, "ok"));

        String adresse = mvc.perform(post("/api/v1/changes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"t\",\"targetService\":\"target-app\",\"requestedBy\":\"p1\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(post(adresse + "/deployments")).andExpect(status().isServiceUnavailable());
        mvc.perform(get(adresse)).andExpect(jsonPath("$.status").value("PAUSED"));
    }
}
