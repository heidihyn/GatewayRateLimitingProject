package com.gateway.api.metrics;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class MetricsService {

    private final ConcurrentLinkedQueue<RequestMetric> recentMetrics = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<String, AtomicLong> totalRequestsByService = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, AtomicLong> totalErrorsByService = new ConcurrentHashMap<>();

    // Keep metrics for the last 5 minutes
    private static final long RETENTION_MS = 5 * 60 * 1000;

    public void recordRequest(String service, String method, String path, int statusCode, long latencyMs) {
        RequestMetric metric = new RequestMetric(
                service, method, path, statusCode, latencyMs, Instant.now().toEpochMilli()
        );
        recentMetrics.add(metric);
        totalRequestsByService.computeIfAbsent(service, k -> new AtomicLong(0)).incrementAndGet();
        if (statusCode >= 400) {
            totalErrorsByService.computeIfAbsent(service, k -> new AtomicLong(0)).incrementAndGet();
        }
    }

    @Scheduled(fixedRate = 30000)
    public void cleanup() {
        long cutoff = System.currentTimeMillis() - RETENTION_MS;
        recentMetrics.removeIf(m -> m.timestamp() < cutoff);
    }

    public Map<String, Object> getMetricsSummary() {
        long now = System.currentTimeMillis();
        long oneMinuteAgo = now - 60_000;
        long fiveMinutesAgo = now - RETENTION_MS;

        List<RequestMetric> recent = recentMetrics.stream()
                .filter(m -> m.timestamp() >= fiveMinutesAgo)
                .toList();

        List<RequestMetric> lastMinute = recent.stream()
                .filter(m -> m.timestamp() >= oneMinuteAgo)
                .toList();

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalRequests", recent.size());
        summary.put("requestsLastMinute", lastMinute.size());

        // Per-service breakdown
        Map<String, List<RequestMetric>> byService = recent.stream()
                .collect(Collectors.groupingBy(RequestMetric::service));

        Map<String, Object> services = new LinkedHashMap<>();
        for (var entry : byService.entrySet()) {
            services.put(entry.getKey(), buildServiceMetrics(entry.getValue(), now));
        }
        summary.put("services", services);

        // Time series: requests per 10-second bucket for last 5 minutes
        summary.put("timeSeries", buildTimeSeries(recent, now));

        return summary;
    }

    private Map<String, Object> buildServiceMetrics(List<RequestMetric> metrics, long now) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("totalRequests", metrics.size());

        long errors = metrics.stream().filter(m -> m.statusCode() >= 400).count();
        result.put("errorCount", errors);
        result.put("errorRate", metrics.isEmpty() ? 0.0 :
                Math.round(errors * 10000.0 / metrics.size()) / 100.0);

        // Latency percentiles
        List<Long> latencies = metrics.stream()
                .map(RequestMetric::latencyMs)
                .sorted()
                .toList();
        if (!latencies.isEmpty()) {
            result.put("p50", percentile(latencies, 50));
            result.put("p95", percentile(latencies, 95));
            result.put("p99", percentile(latencies, 99));
            result.put("avgLatency", latencies.stream().mapToLong(Long::longValue).average().orElse(0));
        }

        // Requests in last minute
        long oneMinuteAgo = now - 60_000;
        long recentCount = metrics.stream().filter(m -> m.timestamp() >= oneMinuteAgo).count();
        result.put("requestsLastMinute", recentCount);

        return result;
    }

    private long percentile(List<Long> sorted, int percentile) {
        int index = (int) Math.ceil(percentile / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(0, index));
    }

    private List<Map<String, Object>> buildTimeSeries(List<RequestMetric> metrics, long now) {
        long bucketSize = 10_000; // 10 second buckets
        int numBuckets = 30; // last 5 minutes = 30 buckets of 10s
        long startTime = now - (numBuckets * bucketSize);

        Map<Long, List<RequestMetric>> buckets = new LinkedHashMap<>();
        for (int i = 0; i < numBuckets; i++) {
            buckets.put(startTime + (i * bucketSize), new ArrayList<>());
        }

        for (RequestMetric m : metrics) {
            long bucketKey = startTime + ((m.timestamp() - startTime) / bucketSize) * bucketSize;
            buckets.computeIfPresent(bucketKey, (k, v) -> { v.add(m); return v; });
        }

        List<Map<String, Object>> series = new ArrayList<>();
        for (var entry : buckets.entrySet()) {
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("timestamp", entry.getKey());
            point.put("requests", entry.getValue().size());
            long errs = entry.getValue().stream().filter(m -> m.statusCode() >= 400).count();
            point.put("errors", errs);
            if (!entry.getValue().isEmpty()) {
                double avgLatency = entry.getValue().stream()
                        .mapToLong(RequestMetric::latencyMs)
                        .average().orElse(0);
                point.put("avgLatency", Math.round(avgLatency));
            } else {
                point.put("avgLatency", 0);
            }
            series.add(point);
        }
        return series;
    }

    public record RequestMetric(String service, String method, String path, int statusCode, long latencyMs, long timestamp) {}
}
