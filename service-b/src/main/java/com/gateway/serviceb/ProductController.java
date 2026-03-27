package com.gateway.serviceb;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private static final Logger log = LoggerFactory.getLogger(ProductController.class);

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getProducts(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] GET /api/products", correlationId);
        simulateLatency();
        return ResponseEntity.ok(List.of(
                Map.of("id", 1, "name", "Laptop", "price", 999.99),
                Map.of("id", 2, "name", "Phone", "price", 699.99),
                Map.of("id", 3, "name", "Tablet", "price", 449.99)
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getProduct(
            @PathVariable int id,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] GET /api/products/{}", correlationId, id);
        simulateLatency();
        return ResponseEntity.ok(Map.of("id", id, "name", "Laptop", "price", 999.99, "stock", 42));
    }

    private void simulateLatency() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextInt(10, 100));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
