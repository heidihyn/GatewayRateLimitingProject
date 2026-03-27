import React from 'react';
import { ServiceMetrics } from '../types/metrics';

interface Props {
  services: Record<string, ServiceMetrics>;
}

const ServiceCards: React.FC<Props> = ({ services }) => {
  const entries = Object.entries(services);

  if (entries.length === 0) {
    return <div style={styles.empty}>No service data yet. Send some requests through the gateway.</div>;
  }

  return (
    <div style={styles.grid}>
      {entries.map(([name, svc]) => (
        <div key={name} style={styles.card}>
          <div style={styles.cardHeader}>
            <span style={styles.serviceName}>{name}</span>
            <span style={{
              ...styles.badge,
              backgroundColor: svc.errorRate > 10 ? '#991b1b' : svc.errorRate > 0 ? '#92400e' : '#166534',
            }}>
              {svc.errorRate}% errors
            </span>
          </div>

          <div style={styles.metricsGrid}>
            <MetricItem label="Requests (5m)" value={svc.totalRequests} />
            <MetricItem label="Req/min" value={svc.requestsLastMinute} />
            <MetricItem label="Errors" value={svc.errorCount} highlight={svc.errorCount > 0} />
            <MetricItem label="p50" value={`${svc.p50 ?? 0}ms`} />
            <MetricItem label="p95" value={`${svc.p95 ?? 0}ms`} />
            <MetricItem label="p99" value={`${svc.p99 ?? 0}ms`} />
          </div>
        </div>
      ))}
    </div>
  );
};

const MetricItem: React.FC<{ label: string; value: string | number; highlight?: boolean }> = ({
  label, value, highlight,
}) => (
  <div style={styles.metricItem}>
    <div style={{ ...styles.metricValue, color: highlight ? '#f87171' : '#f8fafc' }}>
      {value}
    </div>
    <div style={styles.metricLabel}>{label}</div>
  </div>
);

const styles: Record<string, React.CSSProperties> = {
  grid: {
    display: 'grid',
    gridTemplateColumns: 'repeat(auto-fill, minmax(340px, 1fr))',
    gap: '16px',
  },
  card: {
    backgroundColor: '#1e293b',
    borderRadius: '10px',
    padding: '20px',
  },
  cardHeader: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: '16px',
  },
  serviceName: {
    fontSize: '16px',
    fontWeight: 600,
    color: '#f8fafc',
    textTransform: 'capitalize' as const,
  },
  badge: {
    fontSize: '12px',
    padding: '2px 8px',
    borderRadius: '12px',
    color: '#fff',
    fontWeight: 500,
  },
  metricsGrid: {
    display: 'grid',
    gridTemplateColumns: 'repeat(3, 1fr)',
    gap: '12px',
  },
  metricItem: {
    textAlign: 'center' as const,
  },
  metricValue: {
    fontSize: '18px',
    fontWeight: 700,
  },
  metricLabel: {
    fontSize: '11px',
    color: '#64748b',
    marginTop: '2px',
  },
  empty: {
    color: '#64748b',
    fontSize: '14px',
    padding: '20px',
    textAlign: 'center' as const,
  },
};

export default ServiceCards;
