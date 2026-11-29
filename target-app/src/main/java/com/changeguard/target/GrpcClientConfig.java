package com.changeguard.target;

import com.changeguard.health.v1.HealthServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcClientConfig {
    @Bean(destroyMethod = "shutdown")
    ManagedChannel healthChannel(@Value("${changeguard.health.host}") String host,
                                 @Value("${changeguard.health.port}") int port) {
        return ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();   // se reconnecte tout seul
    }

    @Bean
    HealthServiceGrpc.HealthServiceBlockingStub healthStub(ManagedChannel channel) {
        return HealthServiceGrpc.newBlockingStub(channel);
    }
}
