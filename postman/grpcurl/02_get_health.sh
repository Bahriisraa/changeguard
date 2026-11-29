#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
grpcurl -plaintext -d '{"service_name":"${1:-target-app}"}' $HOST changeguard.health.v1.HealthService/GetServiceHealth
