package com.changeguard.health.service;

import com.changeguard.health.v1.HealthStatus;

public record Snapshot(HealthStatus status, double errorRate, long latencyMs, long requests, long errors) {}
