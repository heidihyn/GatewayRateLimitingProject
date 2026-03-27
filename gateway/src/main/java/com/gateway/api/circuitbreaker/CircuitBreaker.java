package com.gateway.api.circuitbreaker;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Circuit breaker implementation with three states:
 * - CLOSED: normal operation, requests pass through
 * - OPEN: service is failing, requests are rejected immediately
 * - HALF_OPEN: cooldown expired, allow a few test requests through
 */
public class CircuitBreaker {

    private final String serviceName;
    private final int failureThreshold;
    private final long cooldownMs;
    private final int halfOpenMaxRequests;

    private final AtomicReference<CircuitBreakerState> state = new AtomicReference<>(CircuitBreakerState.CLOSED);
    private final AtomicInteger consecutiveFailures = new AtomicInteger(0);
    private final AtomicInteger halfOpenSuccesses = new AtomicInteger(0);
    private final AtomicInteger halfOpenAttempts = new AtomicInteger(0);
    private volatile long lastFailureTime = 0;

    public CircuitBreaker(String serviceName, int failureThreshold, long cooldownMs, int halfOpenMaxRequests) {
        this.serviceName = serviceName;
        this.failureThreshold = failureThreshold;
        this.cooldownMs = cooldownMs;
        this.halfOpenMaxRequests = halfOpenMaxRequests;
    }

    public boolean allowRequest() {
        CircuitBreakerState currentState = state.get();

        switch (currentState) {
            case CLOSED:
                return true;
            case OPEN:
                if (System.currentTimeMillis() - lastFailureTime >= cooldownMs) {
                    if (state.compareAndSet(CircuitBreakerState.OPEN, CircuitBreakerState.HALF_OPEN)) {
                        halfOpenAttempts.set(0);
                        halfOpenSuccesses.set(0);
                    }
                    return halfOpenAttempts.incrementAndGet() <= halfOpenMaxRequests;
                }
                return false;
            case HALF_OPEN:
                return halfOpenAttempts.incrementAndGet() <= halfOpenMaxRequests;
            default:
                return true;
        }
    }

    public void recordSuccess() {
        CircuitBreakerState currentState = state.get();
        if (currentState == CircuitBreakerState.HALF_OPEN) {
            int successes = halfOpenSuccesses.incrementAndGet();
            if (successes >= halfOpenMaxRequests) {
                state.set(CircuitBreakerState.CLOSED);
                consecutiveFailures.set(0);
            }
        } else if (currentState == CircuitBreakerState.CLOSED) {
            consecutiveFailures.set(0);
        }
    }

    public void recordFailure() {
        lastFailureTime = System.currentTimeMillis();
        CircuitBreakerState currentState = state.get();

        if (currentState == CircuitBreakerState.HALF_OPEN) {
            state.set(CircuitBreakerState.OPEN);
        } else if (currentState == CircuitBreakerState.CLOSED) {
            if (consecutiveFailures.incrementAndGet() >= failureThreshold) {
                state.set(CircuitBreakerState.OPEN);
            }
        }
    }

    public String getServiceName() { return serviceName; }
    public CircuitBreakerState getState() { return state.get(); }
    public int getConsecutiveFailures() { return consecutiveFailures.get(); }
    public long getLastFailureTime() { return lastFailureTime; }

    public long getCooldownRemainingMs() {
        if (state.get() != CircuitBreakerState.OPEN) return 0;
        long elapsed = System.currentTimeMillis() - lastFailureTime;
        return Math.max(0, cooldownMs - elapsed);
    }
}
