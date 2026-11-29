#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
cd "$(dirname "$0")/../.."
grpcurl -plaintext -import-path contracts -proto health.proto -d '{"service_name":"target-app"}' $HOST changeguard.health.v1.HealthService/GetServiceHealth
