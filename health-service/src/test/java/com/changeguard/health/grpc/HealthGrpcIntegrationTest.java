package com.changeguard.health.grpc;

import static org.junit.jupiter.api.Assertions.*;

import com.changeguard.health.v1.*;
import io.grpc.ManagedChannel;
import io.grpc.Server;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.inprocess.InProcessChannelBuilder;
import io.grpc.inprocess.InProcessServerBuilder;
import java.io.IOException;
import java.util.Iterator;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/** Integration : H2 en memoire + serveur gRPC en memoire (aucun reseau, aucun PostgreSQL). */
@SpringBootTest(properties = "changeguard.grpc.port=0")
@ActiveProfiles("test")
class HealthGrpcIntegrationTest {
    @Autowired HealthGrpcService service;
    private Server server;
    private ManagedChannel channel;
    private HealthServiceGrpc.HealthServiceBlockingStub stub;

    @BeforeEach
    void start() throws IOException {
        String name = InProcessServerBuilder.generateName();
        server = InProcessServerBuilder.forName(name).addService(service).build().start();
        channel = InProcessChannelBuilder.forName(name).build();
        stub = HealthServiceGrpc.newBlockingStub(channel);
    }

    @AfterEach
    void stop() { channel.shutdownNow(); server.shutdownNow(); }

    private void report(String name, long requests, long errors) {
        stub.reportMetrics(ReportMetricsRequest.newBuilder().setServiceName(name)
                .setRequests(requests).setErrors(errors).setLatencyMs(100).build());
    }

    private HealthResponse health(String name) {
        return stub.getServiceHealth(HealthRequest.newBuilder().setServiceName(name).build());
    }

    @Test
    void trois_mesures_a_40_pour_cent_donnent_EN_PANNE() {
        for (int i = 0; i < 3; i++) report("demo", 20, 8);
        HealthResponse r = health("demo");
        assertEquals(HealthStatus.EN_PANNE, r.getStatus());
        assertEquals(40.0, r.getErrorRate(), 0.01);
    }

    @Test
    void trois_mesures_a_20_pour_cent_donnent_DEGRADE() {
        for (int i = 0; i < 3; i++) report("demo-degrade", 20, 4);
        assertEquals(HealthStatus.DEGRADE, health("demo-degrade").getStatus());
    }

    @Test
    void trois_mesures_sans_erreur_donnent_SAIN() {
        for (int i = 0; i < 3; i++) report("demo-sain", 20, 0);
        assertEquals(HealthStatus.SAIN, health("demo-sain").getStatus());
    }

    @Test
    void service_sans_mesure_donne_NOT_FOUND() {
        StatusRuntimeException e = assertThrows(StatusRuntimeException.class, () -> health("jamais-vu"));
        assertEquals(Status.Code.NOT_FOUND, e.getStatus().getCode());
    }

    @Test
    void le_flux_envoie_des_mises_a_jour() {
        report("demo-flux", 20, 0);
        Iterator<MetricsUpdate> it = stub.withDeadlineAfter(3, TimeUnit.SECONDS).streamMetrics(
                MetricsRequest.newBuilder().setServiceName("demo-flux").setIntervalMs(100).build());
        assertEquals(HealthStatus.SAIN, it.next().getStatus());
        assertTrue(it.hasNext());   // une deuxieme mise a jour arrive
    }
}
