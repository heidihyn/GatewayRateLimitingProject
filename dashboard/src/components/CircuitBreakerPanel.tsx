import React from 'react';
import { CircuitBreakerInfo } from '../types/metrics';

interface Props {
  breakers: CircuitBreakerInfo[];
}

const stateColors: Record<string, string> = {
  CLOSED: '#22c55e',
  OPEN: '#ef4444',
  HALF_OPEN: '#f59e0b',
};

const CircuitBreakerPanel: React.FC<Props> = ({ breakers }) => {
  if (breakers.length === 0) {
    return <div style={styles.empty}>No circuit breaker data yet.</div>;
  }

  return (
    <div style={styles.grid}>
      {breakers.map((cb) => (
        <div key={cb.service} style={{
          ...styles.card,
          borderLeft: `4px solid ${stateColors[cb.state] ?? '#64748b'}`,
        }}>
          <div style={styles.cardHeader}>
            <span style={styles.serviceName}>{cb.service}</span>
            <span style={{
              ...styles.stateBadge,
              backgroundColor: stateColors[cb.state] ?? '#64748b',
            }}>
              {cb.state.replace('_', ' ')}
            </span>
          </div>

          <div style={styles.details}>
            <div style={styles.detailRow}>
              <span style={styles.detailLabel}>Consecutive Failures</span>
              <span style={{
                ...styles.detailValue,
                color: cb.consecutiveFailures > 0 ? '#f87171' : '#94a3b8',
              }}>
                {cb.consecutiveFailures}
              </span>
            </div>
            {cb.state === 'OPEN' && cb.cooldownRemainingMs > 0 && (
              <div style={styles.detailRow}>
                <span style={styles.detailLabel}>Cooldown Remaining</span>
                <span style={styles.detailValue}>
                  {Math.ceil(cb.cooldownRemainingMs / 1000)}s
                </span>
              </div>
            )}
            {cb.lastFailureTime > 0 && (
              <div style={styles.detailRow}>
                <span style={styles.detailLabel}>Last Failure</span>
                <span style={styles.detailValue}>
                  {new Date(cb.lastFailureTime).toLocaleTimeString()}
                </span>
              </div>
            )}
          </div>
        </div>
      ))}
    </div>
  );
};

const styles: Record<string, React.CSSProperties> = {
  grid: {
    display: 'grid',
    gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))',
    gap: '16px',
  },
  card: {
    backgroundColor: '#1e293b',
    borderRadius: '10px',
    padding: '16px 20px',
  },
  cardHeader: {
    display: 'flex',
    justifyContent: 'space-between',
    alignItems: 'center',
    marginBottom: '12px',
  },
  serviceName: {
    fontSize: '15px',
    fontWeight: 600,
    color: '#f8fafc',
    textTransform: 'capitalize' as const,
  },
  stateBadge: {
    fontSize: '11px',
    padding: '3px 10px',
    borderRadius: '12px',
    color: '#fff',
    fontWeight: 600,
    letterSpacing: '0.5px',
  },
  details: {
    display: 'flex',
    flexDirection: 'column' as const,
    gap: '8px',
  },
  detailRow: {
    display: 'flex',
    justifyContent: 'space-between',
    fontSize: '13px',
  },
  detailLabel: {
    color: '#64748b',
  },
  detailValue: {
    color: '#94a3b8',
    fontWeight: 500,
  },
  empty: {
    color: '#64748b',
    fontSize: '14px',
    padding: '20px',
    textAlign: 'center' as const,
  },
};

export default CircuitBreakerPanel;
