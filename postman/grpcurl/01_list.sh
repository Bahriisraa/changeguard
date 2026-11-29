#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
grpcurl -plaintext $HOST list
grpcurl -plaintext $HOST describe changeguard.health.v1.HealthService
