# AI Usage Log

## Tools Used
- **Claude Code** (Anthropic) — Used as a coding assistant throughout development

## How AI Was Used

### Architecture & Design
- Discussed trade-offs between Spring Cloud Gateway vs. custom filter chain approach
- Reviewed circuit breaker state machine design (CLOSED → OPEN → HALF_OPEN transitions)
- Evaluated rate limiting algorithms (token bucket vs. sliding window counter)

### Code Generation
- AI assisted with scaffolding the multi-module Maven project structure
- Generated boilerplate for Spring Boot application classes and REST controllers
- Assisted with the Redis Lua script for atomic rate limiting
- Helped structure the React dashboard components and Recharts integration

### What I Accepted
- Filter chain ordering pattern — clean separation of concerns with `@Order` annotations
- Sliding window counter approach for rate limiting — good balance of simplicity and correctness
- In-memory metrics with time-series bucketing — appropriate for the scope
- ConcurrentLinkedQueue for thread-safe metric collection

### What I Modified / Rejected
- Initially suggested using Spring Cloud Gateway with reactive WebFlux throughout — rejected in favor of simpler servlet filters for better debuggability and control
- Suggested using Resilience4j for circuit breaker — rejected in favor of custom implementation for full dashboard visibility into state transitions
- Suggested WebSocket for dashboard updates — kept polling for simplicity, since 5s refresh is adequate for a monitoring dashboard

### What I Wrote Myself
- Overall system architecture and design decisions
- Configuration structure and route mapping logic
- Integration between circuit breaker state and metrics reporting
- Error handling strategy and fail-open policy for rate limiter
- DESIGN.md content and trade-off analysis
