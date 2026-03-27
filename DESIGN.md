# Design Document — API Gateway with Dynamic Rate Limiting & Service Health Dashboard

## Architecture Overview

```
                    ┌─────────────────────────────────────────┐
                    │              React Dashboard             │
                    │  (Traffic charts, latency, circuit state)│
                    └─────────────┬───────────────────────────┘
                                  │ polls /gateway/metrics
                                  │       /gateway/circuit-breakers
                    ┌─────────────▼───────────────────────────┐
                    │            API Gateway (:8080)            │
                    │                                           │
                    │  Filters (ordered chain):                 │
                    │   1. Correlation ID                       │
                    │   2. JWT Authentication                   │
                    │   3. Rate Limiting (Redis)                │
                    │   4. Request Logging                      │
                    │   5. Proxy + Circuit Breaker              │
                    └──┬──────────┬──────────────┬─────────────┘
                       │          │              │
              ┌────────▼──┐ ┌────▼────────┐ ┌───▼──────────┐
              │ Service A  │ │ Service B   │ │ Service C    │
              │ Users      │ │ Products    │ │ Orders       │
              │ :8081      │ │ :8082       │ │ :8083        │
              └────────────┘ └─────────────┘ └──────────────┘
```

## Key Design Decisions

### 1. Filter Chain Architecture (vs. Spring Cloud Gateway)

**Decision:** Custom servlet filter chain instead of Spring Cloud Gateway.

**Why:** Gives full control over the request lifecycle. Each concern (auth, rate limiting, logging) is a separate ordered filter, making the gateway trivially extensible — add a new filter at a new order position. Spring Cloud Gateway uses Netty under the hood, which adds complexity without clear benefit for this scope.

**Trade-off:** Loses built-in reactive routing features, but gains simplicity and debuggability.

### 2. Rate Limiting — Sliding Window Counter with Redis Lua Script

**Algorithm:** Sliding window counter using a Lua script for atomic increment + TTL.

**Why this algorithm:**
- **Token bucket** is great for burst tolerance but more complex to implement atomically in Redis.
- **Fixed window** has the boundary problem (2x burst at window edges).
- **Sliding window counter** provides a good balance: simple, atomic via Lua, and avoids the boundary burst issue.

**Redis Lua script** ensures the GET + INCR + EXPIRE happens atomically — no race conditions between concurrent requests.

**Fail-open policy:** If Redis is down, requests are allowed through. This is intentional — availability over strict rate enforcement. In production, you'd alert on Redis failures.

**Configurability:** Per-endpoint and per-user limits are defined in `application.yml`. New endpoints inherit the global default.

### 3. Circuit Breaker — Custom State Machine

**States:**
- **CLOSED** — Normal operation. Consecutive failures are tracked.
- **OPEN** — Failures exceeded threshold. Requests are immediately rejected with 503. Cooldown timer starts.
- **HALF_OPEN** — After cooldown expires, allow a small number of probe requests. If they succeed, transition back to CLOSED. If any fail, go back to OPEN.

**Why custom instead of Resilience4j:**
- Full transparency into state transitions for the dashboard.
- Simple enough to implement correctly for this scope.
- No annotation magic — easy to test and reason about.

**Configuration:**
- `failureThreshold: 5` — consecutive failures before opening
- `cooldownMs: 30000` — time before trying half-open
- `halfOpenMaxRequests: 3` — probe requests in half-open state

### 4. Metrics Aggregation — In-Memory with Time-Series Bucketing

**Decision:** In-memory `ConcurrentLinkedQueue` with 10-second buckets, 5-minute retention.

**Why not a time-series database (InfluxDB, Prometheus):**
- For this scope, in-memory is sufficient and adds zero operational complexity.
- Scheduled cleanup prevents memory growth.
- The dashboard only needs the last 5 minutes of data.

**Aggregation:** Metrics are computed on-read, not on-write. This simplifies the write path (just append) and keeps the read path flexible for different aggregation windows.

**Percentile calculation:** Uses simple sorted-list percentile, computed per-request on the dashboard poll. With 5-minute retention and typical traffic, the sorted list stays small.

### 5. Correlation ID Propagation

Every request gets a `X-Correlation-ID` header (generated if not present). This ID:
- Is injected into SLF4J MDC for structured logging
- Is forwarded to downstream services
- Is returned in the response header
- Appears in all log lines via the logging pattern

This enables tracing a single request across all services by grep on the correlation ID.

### 6. JWT Authentication

- Stateless token validation at the gateway level
- Downstream services don't need to re-validate — the gateway is the trust boundary
- `/auth/token` endpoint for generating test tokens (would be replaced by a real identity provider in production)
- `/gateway/*` endpoints are unauthenticated (dashboard API)

### 7. Frontend — React with Recharts

**Why Recharts:** Lightweight, composable, good TypeScript support. No need for a heavyweight dashboarding framework.

**Polling interval:** 5 seconds. WebSocket/SSE would be lower latency but adds server-side complexity. For a monitoring dashboard, 5s polling is a pragmatic choice.

## Extensibility

Adding new functionality follows clear patterns:

- **New route:** Add entry to `gateway.routes` in `application.yml`
- **New middleware:** Create a new `Filter` implementation with an `@Order` annotation
- **New downstream service:** Create a new Spring Boot module, add its port/route to config
- **Request transformation / header injection:** Add a filter between authentication and proxy

## Assumptions

1. All downstream services run on localhost (single-machine deployment for demo)
2. Redis is available locally (via Docker Compose)
3. JWT secret is shared via config (would use a vault/KMS in production)
4. Service C intentionally fails every 5th request to demo the circuit breaker
5. Rate limits reset on a 60-second sliding window

## What I Would Add in Production

- **Retry with exponential backoff** before circuit breaker trips
- **Distributed rate limiting** with Redis cluster
- **Health check endpoints** on downstream services for proactive circuit breaking
- **Prometheus + Grafana** for persistent metrics and alerting
- **Request body size limits** and timeout configuration per-route
- **Load balancing** across multiple instances of each downstream service
- **mTLS** between gateway and downstream services
