#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
# Ctrl+C pour arreter
grpcurl -plaintext -d '{"service_name":"${1:-target-app}","interval_ms":1000}' $HOST changeguard.health.v1.HealthService/StreamMetrics
