package com.gateway.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
@ConfigurationProperties(prefix = "gateway")
public class GatewayConfig {

    private String jwtSecret = "my-super-secret-key-for-jwt-tokens-that-is-at-least-256-bits-long-enough";
    private Map<String, RouteConfig> routes = new HashMap<>();
    private RateLimitConfig rateLimit = new RateLimitConfig();
    private CircuitBreakerConfig circuitBreaker = new CircuitBreakerConfig();

    public String getJwtSecret() { return jwtSecret; }
    public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
    public Map<String, RouteConfig> getRoutes() { return routes; }
    public void setRoutes(Map<String, RouteConfig> routes) { this.routes = routes; }
    public RateLimitConfig getRateLimit() { return rateLimit; }
    public void setRateLimit(RateLimitConfig rateLimit) { this.rateLimit = rateLimit; }
    public CircuitBreakerConfig getCircuitBreaker() { return circuitBreaker; }
    public void setCircuitBreaker(CircuitBreakerConfig circuitBreaker) { this.circuitBreaker = circuitBreaker; }

    public static class RouteConfig {
        private String target;
        private String pathPrefix;

        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }
        public String getPathPrefix() { return pathPrefix; }
        public void setPathPrefix(String pathPrefix) { this.pathPrefix = pathPrefix; }
    }

    public static class RateLimitConfig {
        private int requestsPerMinute = 60;
        private Map<String, Integer> perEndpoint = new HashMap<>();

        public int getRequestsPerMinute() { return requestsPerMinute; }
        public void setRequestsPerMinute(int requestsPerMinute) { this.requestsPerMinute = requestsPerMinute; }
        public Map<String, Integer> getPerEndpoint() { return perEndpoint; }
        public void setPerEndpoint(Map<String, Integer> perEndpoint) { this.perEndpoint = perEndpoint; }
    }

    public static class CircuitBreakerConfig {
        private int failureThreshold = 5;
        private long cooldownMs = 30000;
        private int halfOpenMaxRequests = 3;

        public int getFailureThreshold() { return failureThreshold; }
        public void setFailureThreshold(int failureThreshold) { this.failureThreshold = failureThreshold; }
        public long getCooldownMs() { return cooldownMs; }
        public void setCooldownMs(long cooldownMs) { this.cooldownMs = cooldownMs; }
        public int getHalfOpenMaxRequests() { return halfOpenMaxRequests; }
        public void setHalfOpenMaxRequests(int halfOpenMaxRequests) { this.halfOpenMaxRequests = halfOpenMaxRequests; }
    }
}
