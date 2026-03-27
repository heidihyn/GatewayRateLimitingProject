package com.gateway.servicea;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private static final Logger log = LoggerFactory.getLogger(UserController.class);

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getUsers(
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] GET /api/users", correlationId);
        return ResponseEntity.ok(List.of(
                Map.of("id", 1, "name", "Alice", "email", "alice@example.com"),
                Map.of("id", 2, "name", "Bob", "email", "bob@example.com"),
                Map.of("id", 3, "name", "Charlie", "email", "charlie@example.com")
        ));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getUser(
            @PathVariable int id,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] GET /api/users/{}", correlationId, id);
        return ResponseEntity.ok(Map.of("id", id, "name", "Alice", "email", "alice@example.com"));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createUser(
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "X-Correlation-ID", required = false) String correlationId) {
        log.info("[correlationId={}] POST /api/users - body: {}", correlationId, body);
        body.put("id", 100);
        return ResponseEntity.status(201).body(body);
    }
}
