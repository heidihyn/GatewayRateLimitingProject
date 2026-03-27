package com.gateway.servicec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private static final Logger log = LoggerFactory.getLogger(OrderController.class);
    private final AtomicInteger requestCount = new AtomicInteger(0);

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getOrders(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] GET /api/orders", correlationId);
        maybeFailForDemo();
        return ResponseEntity.ok(List.of(
                Map.of("id", 1001, "product", "Laptop", "quantity", 1, "status", "shipped"),
                Map.of("id", 1002, "product", "Phone", "quantity", 2, "status", "pending")
        ));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createOrder(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] POST /api/orders - body: {}", correlationId, body);
        maybeFailForDemo();
        return ResponseEntity.status(201).body(Map.of(
                "id", ThreadLocalRandom.current().nextInt(2000, 9999),
                "status", "created",
                "timestamp", Instant.now().toString()
        ));
    }

    /**
     * Simulates intermittent failures: every 5th request fails with 500.
     * This lets us demo the circuit breaker.
     */
    private void maybeFailForDemo() {
        int count = requestCount.incrementAndGet();
        if (count % 5 == 0) {
            log.warn("Simulating failure on request #{}", count);
            throw new RuntimeException("Simulated downstream failure");
        }
    }
}
