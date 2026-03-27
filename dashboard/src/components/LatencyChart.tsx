import React from 'react';
import {
  LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, ResponsiveContainer,
} from 'recharts';
import { TimeSeriesPoint } from '../types/metrics';

interface Props {
  timeSeries: TimeSeriesPoint[];
}

const LatencyChart: React.FC<Props> = ({ timeSeries }) => {
  const data = timeSeries.map((point) => ({
    time: new Date(point.timestamp).toLocaleTimeString([], {
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    }),
    latency: point.avgLatency,
  }));

  return (
    <ResponsiveContainer width="100%" height={280}>
      <LineChart data={data}>
        <CartesianGrid strokeDasharray="3 3" stroke="#334155" />
        <XAxis dataKey="time" tick={{ fill: '#94a3b8', fontSize: 11 }} interval="preserveStartEnd" />
        <YAxis tick={{ fill: '#94a3b8', fontSize: 11 }} unit="ms" />
        <Tooltip
          contentStyle={{ backgroundColor: '#1e293b', border: '1px solid #334155', borderRadius: '8px' }}
          labelStyle={{ color: '#f8fafc' }}
        />
        <Line
          type="monotone"
          dataKey="latency"
          stroke="#a78bfa"
          strokeWidth={2}
          dot={false}
          name="Avg Latency (ms)"
        />
      </LineChart>
    </ResponsiveContainer>
  );
};

export default LatencyChart;
