package com.changeguard.health.grpc;

import io.grpc.BindableService;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.protobuf.services.ProtoReflectionService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Demarre le serveur gRPC a la main (pas de starter). Le service actif est reel ou mock selon le profil. */
@Component
public class GrpcServerRunner {
    private static final Logger log = LoggerFactory.getLogger(GrpcServerRunner.class);
    private final Server server;

    public GrpcServerRunner(BindableService service, @Value("${changeguard.grpc.port}") int port) {
        this.server = ServerBuilder.forPort(port)
                .addService(service)
                .addService(ProtoReflectionService.newInstance())   // pour grpcurl sans .proto
                .build();
    }

    @PostConstruct
    void start() throws IOException {
        server.start();
        log.info("Serveur gRPC demarre sur le port {}", server.getPort());
    }

    @PreDestroy
    void stop() throws InterruptedException {
        server.shutdown();
        server.awaitTermination(5, TimeUnit.SECONDS);
    }
}
