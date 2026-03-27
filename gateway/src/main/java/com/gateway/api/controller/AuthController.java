package com.gateway.api.controller;

import com.gateway.api.security.JwtUtil;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Auth endpoint to generate JWT tokens for testing.
 * In a real system, this would validate credentials against a user store.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final JwtUtil jwtUtil;

    public AuthController(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @PostMapping("/token")
    public ResponseEntity<Map<String, String>> generateToken(@RequestBody Map<String, String> request) {
        String username = request.getOrDefault("username", "anonymous");
        String role = request.getOrDefault("role", "user");

        String token = jwtUtil.generateToken(username, role);

        return ResponseEntity.ok(Map.of(
                "token", token,
                "type", "Bearer",
                "expiresIn", "3600"
        ));
    }
}
