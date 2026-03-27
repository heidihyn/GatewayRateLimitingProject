# API Gateway with Dynamic Rate Limiting & Service Health Dashboard

A lightweight API gateway that proxies requests to mock downstream microservices, with JWT authentication, Redis-backed rate limiting, circuit breaker pattern, and a real-time React dashboard.

## Prerequisites

- Java 17+
- Maven 3.8+
- Node.js 18+ and npm
- Docker (for Redis)

## Quick Start

### 1. Start Redis

```bash
docker-compose up -d
```

### 2. Build & Run Backend Services

```bash
# Build all modules
mvn clean package -DskipTests

# Start downstream services (each in a separate terminal)
java -jar service-a/target/service-a-1.0.0.jar
java -jar service-b/target/service-b-1.0.0.jar
java -jar service-c/target/service-c-1.0.0.jar

# Start the API Gateway
java -jar gateway/target/gateway-1.0.0.jar
```

### 3. Start the Dashboard

```bash
cd dashboard
npm install
npm start
```

The dashboard opens at http://localhost:3000 and proxies API calls to the gateway at http://localhost:8080.

## Testing the Gateway

### Get a JWT Token

```bash
curl -X POST http://localhost:8080/auth/token \
  -H "Content-Type: application/json" \
  -d '{"username": "alice", "role": "admin"}'
```

### Make Authenticated Requests

```bash
TOKEN="<paste token from above>"

# Users service
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/users

# Products service
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/products

# Orders service (fails every 5th request to demo circuit breaker)
curl -H "Authorization: Bearer $TOKEN" http://localhost:8080/api/orders
```

### Test Rate Limiting

```bash
# Rapid-fire requests to trigger rate limit
for i in $(seq 1 70); do
  curl -s -o /dev/null -w "%{http_code}\n" \
    -H "Authorization: Bearer $TOKEN" \
    http://localhost:8080/api/users
done
```

### View Gateway Metrics

```bash
# Metrics summary
curl http://localhost:8080/gateway/metrics | jq

# Circuit breaker states
curl http://localhost:8080/gateway/circuit-breakers | jq

# Gateway health
curl http://localhost:8080/gateway/health | jq
```

## Architecture

| Component | Port | Description |
|-----------|------|-------------|
| API Gateway | 8080 | Proxy, auth, rate limiting, circuit breaker |
| Service A (Users) | 8081 | Mock user service |
| Service B (Products) | 8082 | Mock product service with simulated latency |
| Service C (Orders) | 8083 | Mock order service with simulated failures |
| React Dashboard | 3000 | Real-time monitoring UI |
| Redis | 6379 | Rate limiting storage |

## Project Structure

```
├── gateway/           # API Gateway (Spring Boot)
│   └── src/main/java/com/gateway/api/
│       ├── config/          # Gateway & route configuration
│       ├── filter/           # Ordered filter chain (auth, rate limit, logging)
│       ├── circuitbreaker/  # Circuit breaker state machine
│       ├── ratelimit/       # Redis-backed sliding window rate limiter
│       ├── metrics/         # In-memory metrics collection
│       ├── security/        # JWT utility
│       └── controller/      # Proxy + dashboard API controllers
├── service-a/         # User Service
├── service-b/         # Product Service
├── service-c/         # Order Service
├── dashboard/         # React/TypeScript dashboard
├── DESIGN.md          # Architecture decisions & trade-offs
└── AI_USAGE.md        # AI tool usage log
```
