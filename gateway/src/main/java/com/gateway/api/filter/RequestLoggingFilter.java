package com.gateway.api.filter;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@Order(FilterOrder.LOGGING)
public class RequestLoggingFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RequestLoggingFilter.class);

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String path = httpRequest.getRequestURI();
        if (path.startsWith("/gateway/") || path.equals("/health")) {
            chain.doFilter(request, response);
            return;
        }

        long startTime = System.currentTimeMillis();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        String method = httpRequest.getMethod();
        String userId = (String) request.getAttribute("userId");

        log.info("[correlationId={}] >>> {} {} user={} remoteAddr={}",
                correlationId, method, path, userId, httpRequest.getRemoteAddr());

        try {
            chain.doFilter(request, response);
        } finally {
            long duration = System.currentTimeMillis() - startTime;
            log.info("[correlationId={}] <<< {} {} status={} latency={}ms",
                    correlationId, method, path, httpResponse.getStatus(), duration);
        }
    }
}
