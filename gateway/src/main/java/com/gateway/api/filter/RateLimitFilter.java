package com.gateway.api.filter;

import com.gateway.api.ratelimit.RateLimiter;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(FilterOrder.RATE_LIMIT)
public class RateLimitFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private final RateLimiter rateLimiter;

    public RateLimitFilter(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI();
        if (path.startsWith("/gateway/") || path.startsWith("/auth/") || path.equals("/health")) {
            chain.doFilter(request, response);
            return;
        }

        String userId = (String) request.getAttribute("userId");
        if (userId == null) {
            userId = httpRequest.getRemoteAddr();
        }

        // Normalize endpoint for rate limiting (e.g., /api/users/123 -> /api/users)
        String endpoint = normalizeEndpoint(path);
        long remaining = rateLimiter.tryAcquire(userId, endpoint);

        int limit = rateLimiter.getLimit(endpoint);
        httpResponse.setHeader("X-RateLimit-Limit", String.valueOf(limit));

        if (remaining < 0) {
            log.warn("Rate limit exceeded for user={} endpoint={}", userId, endpoint);
            long retryAfter = rateLimiter.getTtl(userId, endpoint);
            httpResponse.setHeader("X-RateLimit-Remaining", "0");
            httpResponse.setHeader("Retry-After", String.valueOf(retryAfter));
            httpResponse.setStatus(429);
            httpResponse.setContentType("application/json");
            httpResponse.getWriter().write(
                    "{\"error\":\"Rate limit exceeded\",\"retryAfter\":" + retryAfter + "}");
            return;
        }

        httpResponse.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
        chain.doFilter(request, response);
    }

    private String normalizeEndpoint(String path) {
        // Strip trailing numbers (IDs) from path segments
        return path.replaceAll("/\\d+$", "");
    }
}
