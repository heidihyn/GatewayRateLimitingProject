package com.gateway.api.controller;

import com.gateway.api.circuitbreaker.CircuitBreaker;
import com.gateway.api.circuitbreaker.CircuitBreakerRegistry;
import com.gateway.api.metrics.MetricsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/gateway")
public class GatewayDashboardController {

    private final MetricsService metricsService;
    private final CircuitBreakerRegistry circuitBreakerRegistry;

    public GatewayDashboardController(MetricsService metricsService,
                                       CircuitBreakerRegistry circuitBreakerRegistry) {
        this.metricsService = metricsService;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
    }

    @GetMapping("/metrics")
    public ResponseEntity<Map<String, Object>> getMetrics() {
        return ResponseEntity.ok(metricsService.getMetricsSummary());
    }

    @GetMapping("/circuit-breakers")
    public ResponseEntity<List<Map<String, Object>>> getCircuitBreakers() {
        List<Map<String, Object>> breakers = circuitBreakerRegistry.getAllBreakers().stream()
                .map(this::mapBreaker)
                .toList();
        return ResponseEntity.ok(breakers);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> health = new LinkedHashMap<>();
        health.put("status", "UP");
        health.put("gateway", "running");
        health.put("circuitBreakers", circuitBreakerRegistry.getAllBreakers().stream()
                .map(this::mapBreaker).toList());
        return ResponseEntity.ok(health);
    }

    private Map<String, Object> mapBreaker(CircuitBreaker breaker) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("service", breaker.getServiceName());
        map.put("state", breaker.getState().name());
        map.put("consecutiveFailures", breaker.getConsecutiveFailures());
        map.put("cooldownRemainingMs", breaker.getCooldownRemainingMs());
        map.put("lastFailureTime", breaker.getLastFailureTime());
        return map;
    }
}
