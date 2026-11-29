#!/usr/bin/env bash
HOST=${HOST:-localhost:9090}
# usage : ./04_report_metrics.sh demo 20 4 120
grpcurl -plaintext -d "{\"service_name\":\"${1:-demo}\",\"requests\":${2:-20},\"errors\":${3:-4},\"latency_ms\":${4:-120}}" $HOST changeguard.health.v1.HealthService/ReportMetrics
