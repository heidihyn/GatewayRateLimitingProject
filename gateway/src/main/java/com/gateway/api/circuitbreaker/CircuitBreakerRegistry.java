package com.gateway.api.circuitbreaker;

import com.gateway.api.config.GatewayConfig;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class CircuitBreakerRegistry {

    private final ConcurrentHashMap<String, CircuitBreaker> breakers = new ConcurrentHashMap<>();
    private final GatewayConfig config;

    public CircuitBreakerRegistry(GatewayConfig config) {
        this.config = config;
    }

    public CircuitBreaker getBreaker(String serviceName) {
        return breakers.computeIfAbsent(serviceName, name ->
                new CircuitBreaker(
                        name,
                        config.getCircuitBreaker().getFailureThreshold(),
                        config.getCircuitBreaker().getCooldownMs(),
                        config.getCircuitBreaker().getHalfOpenMaxRequests()
                )
        );
    }

    public Collection<CircuitBreaker> getAllBreakers() {
        return breakers.values();
    }
}
