export interface TimeSeriesPoint {
  timestamp: number;
  requests: number;
  errors: number;
  avgLatency: number;
}

export interface ServiceMetrics {
  totalRequests: number;
  errorCount: number;
  errorRate: number;
  p50: number;
  p95: number;
  p99: number;
  avgLatency: number;
  requestsLastMinute: number;
}

export interface MetricsSummary {
  totalRequests: number;
  requestsLastMinute: number;
  services: Record<string, ServiceMetrics>;
  timeSeries: TimeSeriesPoint[];
}

export interface CircuitBreakerInfo {
  service: string;
  state: 'CLOSED' | 'OPEN' | 'HALF_OPEN';
  consecutiveFailures: number;
  cooldownRemainingMs: number;
  lastFailureTime: number;
}
