package com.gateway.api.controller;

import com.gateway.api.circuitbreaker.CircuitBreaker;
import com.gateway.api.circuitbreaker.CircuitBreakerRegistry;
import com.gateway.api.config.GatewayConfig;
import com.gateway.api.filter.CorrelationIdFilter;
import com.gateway.api.metrics.MetricsService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@RestController
public class ProxyController {

    private static final Logger log = LoggerFactory.getLogger(ProxyController.class);

    private final GatewayConfig config;
    private final WebClient.Builder webClientBuilder;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final MetricsService metricsService;

    public ProxyController(GatewayConfig config, WebClient.Builder webClientBuilder,
                           CircuitBreakerRegistry circuitBreakerRegistry, MetricsService metricsService) {
        this.config = config;
        this.webClientBuilder = webClientBuilder;
        this.circuitBreakerRegistry = circuitBreakerRegistry;
        this.metricsService = metricsService;
    }

    @RequestMapping("/api/**")
    public ResponseEntity<String> proxy(HttpServletRequest request,
                                         @RequestBody(required = false) String body) {
        long startTime = System.currentTimeMillis();
        String path = request.getRequestURI();
        String method = request.getMethod();
        String correlationId = (String) request.getAttribute(CorrelationIdFilter.MDC_KEY);

        // Resolve which downstream service to route to
        Optional<Map.Entry<String, GatewayConfig.RouteConfig>> route = resolveRoute(path);
        if (route.isEmpty()) {
            return ResponseEntity.status(404)
                    .body("{\"error\":\"No route found for path: " + path + "\"}");
        }

        String serviceName = route.get().getKey();
        GatewayConfig.RouteConfig routeConfig = route.get().getValue();
        String targetUrl = routeConfig.getTarget() + path;

        // Circuit breaker check
        CircuitBreaker breaker = circuitBreakerRegistry.getBreaker(serviceName);
        if (!breaker.allowRequest()) {
            log.warn("[correlationId={}] Circuit breaker OPEN for service={}", correlationId, serviceName);
            long latency = System.currentTimeMillis() - startTime;
            metricsService.recordRequest(serviceName, method, path, 503, latency);
            return ResponseEntity.status(503)
                    .body("{\"error\":\"Service temporarily unavailable\",\"service\":\"" + serviceName +
                            "\",\"circuitBreaker\":\"OPEN\",\"cooldownRemainingMs\":" +
                            breaker.getCooldownRemainingMs() + "}");
        }

        log.info("[correlationId={}] Proxying {} {} -> {}", correlationId, method, path, targetUrl);

        try {
            WebClient client = webClientBuilder.build();
            WebClient.RequestBodySpec requestSpec = client.method(HttpMethod.valueOf(method))
                    .uri(targetUrl)
                    .header(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId)
                    .header("X-Forwarded-For", request.getRemoteAddr());

            // Copy relevant headers
            String contentType = request.getContentType();
            if (contentType != null) {
                requestSpec.header(HttpHeaders.CONTENT_TYPE, contentType);
            }

            Mono<ResponseEntity<String>> responseMono;
            if (body != null && !body.isEmpty()) {
                responseMono = requestSpec.bodyValue(body)
                        .retrieve()
                        .toEntity(String.class);
            } else {
                responseMono = requestSpec.retrieve()
                        .toEntity(String.class);
            }

            ResponseEntity<String> response = responseMono
                    .timeout(Duration.ofSeconds(10))
                    .block();

            long latency = System.currentTimeMillis() - startTime;
            int statusCode = response != null ? response.getStatusCode().value() : 500;
            metricsService.recordRequest(serviceName, method, path, statusCode, latency);
            breaker.recordSuccess();

            log.info("[correlationId={}] Response from {} - status={} latency={}ms",
                    correlationId, serviceName, statusCode, latency);

            return ResponseEntity.status(statusCode)
                    .header(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId)
                    .body(response != null ? response.getBody() : null);

        } catch (Exception e) {
            long latency = System.currentTimeMillis() - startTime;
            breaker.recordFailure();

            int statusCode = 502;
            if (e.getCause() instanceof WebClientResponseException wce) {
                statusCode = wce.getStatusCode().value();
            }

            metricsService.recordRequest(serviceName, method, path, statusCode, latency);

            log.error("[correlationId={}] Error proxying to {} - {} latency={}ms",
                    correlationId, serviceName, e.getMessage(), latency);

            return ResponseEntity.status(statusCode)
                    .header(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId)
                    .body("{\"error\":\"Downstream service error\",\"service\":\"" + serviceName +
                            "\",\"message\":\"" + e.getMessage().replace("\"", "'") + "\"}");
        }
    }

    private Optional<Map.Entry<String, GatewayConfig.RouteConfig>> resolveRoute(String path) {
        return config.getRoutes().entrySet().stream()
                .filter(entry -> path.startsWith(entry.getValue().getPathPrefix()))
                .findFirst();
    }
}
