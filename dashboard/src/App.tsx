import React, { useState, useEffect, useCallback } from 'react';
import { MetricsSummary, CircuitBreakerInfo } from './types/metrics';
import TrafficChart from './components/TrafficChart';
import LatencyChart from './components/LatencyChart';
import ServiceCards from './components/ServiceCards';
import CircuitBreakerPanel from './components/CircuitBreakerPanel';

const API_BASE = '/gateway';

const App: React.FC = () => {
  const [metrics, setMetrics] = useState<MetricsSummary | null>(null);
  const [circuitBreakers, setCircuitBreakers] = useState<CircuitBreakerInfo[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [lastUpdated, setLastUpdated] = useState<Date | null>(null);

  const fetchData = useCallback(async () => {
    try {
      const [metricsRes, cbRes] = await Promise.all([
        fetch(`${API_BASE}/metrics`),
        fetch(`${API_BASE}/circuit-breakers`),
      ]);

      if (!metricsRes.ok || !cbRes.ok) {
        throw new Error('Failed to fetch gateway data');
      }

      const metricsData: MetricsSummary = await metricsRes.json();
      const cbData: CircuitBreakerInfo[] = await cbRes.json();

      setMetrics(metricsData);
      setCircuitBreakers(cbData);
      setError(null);
      setLastUpdated(new Date());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unknown error');
    }
  }, []);

  useEffect(() => {
    fetchData();
    const interval = setInterval(fetchData, 5000);
    return () => clearInterval(interval);
  }, [fetchData]);

  return (
    <div style={styles.container}>
      <header style={styles.header}>
        <h1 style={styles.title}>API Gateway Dashboard</h1>
        <div style={styles.headerRight}>
          {lastUpdated && (
            <span style={styles.lastUpdated}>
              Last updated: {lastUpdated.toLocaleTimeString()}
            </span>
          )}
          <button onClick={fetchData} style={styles.refreshBtn}>
            Refresh
          </button>
        </div>
      </header>

      {error && (
        <div style={styles.errorBanner}>
          Connection error: {error}. Retrying every 5s...
        </div>
      )}

      {/* Summary stats */}
      <div style={styles.summaryRow}>
        <div style={styles.statCard}>
          <div style={styles.statValue}>{metrics?.totalRequests ?? 0}</div>
          <div style={styles.statLabel}>Total Requests (5m)</div>
        </div>
        <div style={styles.statCard}>
          <div style={styles.statValue}>{metrics?.requestsLastMinute ?? 0}</div>
          <div style={styles.statLabel}>Requests (1m)</div>
        </div>
        <div style={styles.statCard}>
          <div style={styles.statValue}>
            {Object.keys(metrics?.services ?? {}).length}
          </div>
          <div style={styles.statLabel}>Active Services</div>
        </div>
        <div style={styles.statCard}>
          <div style={{
            ...styles.statValue,
            color: circuitBreakers.some(cb => cb.state === 'OPEN') ? '#ef4444' : '#22c55e'
          }}>
            {circuitBreakers.filter(cb => cb.state === 'OPEN').length}
          </div>
          <div style={styles.statLabel}>Open Circuits</div>
        </div>
      </div>

      {/* Charts row */}
      <div style={styles.chartsRow}>
        <div style={styles.chartCard}>
          <h3 style={styles.cardTitle}>Request Volume & Errors</h3>
          <TrafficChart timeSeries={metrics?.timeSeries ?? []} />
        </div>
        <div style={styles.chartCard}>
          <h3 style={styles.cardTitle}>Average Latency (ms)</h3>
          <LatencyChart timeSeries={metrics?.timeSeries ?? []} />
        </div>
      </div>

      {/* Service cards */}
      <div style={styles.section}>
        <h3 style={styles.sectionTitle}>Service Metrics</h3>
        <ServiceCards services={metrics?.services ?? {}} />
      </div>

      {/* Circuit breakers */}
      <div style={styles.section}>
        <h3 style={styles.sectionTitle}>Circuit Breaker States</h3>
        <CircuitBreakerPanel breakers={circuitBreakers} />
      </div>
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  container: {
    fontFamily: '-apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif',
    backgroundColor: '#0f172a',
    color: '#e2e8f0',
    minHeight: '100vh',
    padding: '20px',
  },
  header: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: '24px',
    borderBottom: '1px solid #1e293b',
    paddingBottom: '16px',
  },
  title: {
    fontSize: '24px',
    fontWeight: 700,
    margin: 0,
    color: '#f8fafc',
  },
  headerRight: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
  },
  lastUpdated: {
    fontSize: '13px',
    color: '#94a3b8',
  },
  refreshBtn: {
    padding: '6px 16px',
    backgroundColor: '#3b82f6',
    color: 'white',
    border: 'none',
    borderRadius: '6px',
    cursor: 'pointer',
    fontSize: '13px',
  },
  errorBanner: {
    backgroundColor: '#991b1b',
    color: '#fecaca',
    padding: '10px 16px',
    borderRadius: '8px',
    marginBottom: '16px',
    fontSize: '14px',
  },
  summaryRow: {
    display: 'grid',
    gridTemplateColumns: 'repeat(4, 1fr)',
    gap: '16px',
    marginBottom: '24px',
  },
  statCard: {
    backgroundColor: '#1e293b',
    borderRadius: '10px',
    padding: '20px',
    textAlign: 'center' as const,
  },
  statValue: {
    fontSize: '32px',
    fontWeight: 700,
    color: '#f8fafc',
  },
  statLabel: {
    fontSize: '13px',
    color: '#94a3b8',
    marginTop: '4px',
  },
  chartsRow: {
    display: 'grid',
    gridTemplateColumns: '1fr 1fr',
    gap: '16px',
    marginBottom: '24px',
  },
  chartCard: {
    backgroundColor: '#1e293b',
    borderRadius: '10px',
    padding: '20px',
  },
  cardTitle: {
    margin: '0 0 16px 0',
    fontSize: '15px',
    fontWeight: 600,
    color: '#cbd5e1',
  },
  section: {
    marginBottom: '24px',
  },
  sectionTitle: {
    fontSize: '16px',
    fontWeight: 600,
    marginBottom: '12px',
    color: '#cbd5e1',
  },
};

export default App;
