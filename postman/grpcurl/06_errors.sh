#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
echo '--- INVALID_ARGUMENT'; grpcurl -plaintext -d '{"service_name":""}' $HOST changeguard.health.v1.HealthService/GetServiceHealth
echo '--- NOT_FOUND'; grpcurl -plaintext -d '{"service_name":"jamais-vu"}' $HOST changeguard.health.v1.HealthService/GetServiceHealth
