import { IconCircleCheck, IconClock, IconClockBolt, IconHourglass, IconCopy, IconRefresh, IconMailExclamation, IconAlertTriangle } from '@tabler/icons-react';
import { useMemo } from 'react';
import { LineChart } from '@mantine/charts';
import { IconFlask } from '@tabler/icons-react';
import { Panel, MetricCard, Empty } from '../components/common/Display';
import { gridDefaults } from '../components/charts/SpendCharts';
import chart from '../components/charts/Charts.module.css';
import { useDashboard } from '../hooks/useDashboard';
import { pipelineMetrics } from '../services/selectors';
import { number, shortDay } from '../utils/format';
import styles from './Pages.module.css';

const xAxisProps = { minTickGap: 26, tickMargin: 9, interval: 'preserveStartEnd' as const, fontSize: 12 };
const yAxisProps = { width: 38, tickMargin: 7, fontSize: 12, domain: [0, 'auto'] as [number, string], allowDecimals: false, tickFormatter: number };
const chartProps = { margin: { top: 8, right: 12, bottom: 4, left: 0 }, accessibilityLayer: true };

export function PipelineHealth() {
  const { snapshot, records, range, tenantId } = useDashboard();
  const metrics = useMemo(() => pipelineMetrics(snapshot, records, range, tenantId), [snapshot, records, range, tenantId]);
  return <div className={styles.pageStack}>
    <div className={styles.metricsNotice}>
      <IconFlask size={16} stroke={1.75} aria-hidden /> Simulated pipeline metrics for the selected tenant and dates.
    </div>
    <div className={styles.metrics}>
      <MetricCard icon={IconCircleCheck} title="Processed events" value={number(metrics.processed)} description="Successful usage events" />
      <MetricCard icon={IconClock} title="Processing latency · p50" value={metrics.processed ? number(metrics.p50) : '—'} unit="ms" description="Median processing time" />
      <MetricCard icon={IconClockBolt} title="Processing latency · p95" value={metrics.processed ? number(metrics.p95) : '—'} unit="ms" description="95th percentile processing time" />
      <MetricCard icon={IconHourglass} title="Kafka consumer lag" value={metrics.lastSampleDate ? number(metrics.lag) : '—'} unit="events"
        description={metrics.lastSampleDate ? 'Last sample · ' + shortDay(metrics.lastSampleDate) : 'No samples in selected period'} />
    </div>
    <div className={styles.twoColumns}>
      <Panel title="Event throughput" description="Successful events processed per day">
        {metrics.series.length ? <div className={chart.chartBody}>
          <LineChart {...gridDefaults} h={204} data={metrics.series} dataKey="day" aria-label="Daily processed event count"
            series={[{ name: 'processed', label: 'Processed events', color: 'var(--chart)' }]}
            withDots={metrics.series.length === 1} valueFormatter={number} xAxisProps={xAxisProps} yAxisProps={yAxisProps}
            lineChartProps={chartProps} curveType="linear" strokeWidth={2} lineProps={{ isAnimationActive: false }} />
        </div> : <Empty title="No throughput samples" />}
      </Panel>
      <Panel title="Processing latency" description="Daily p50 and p95 latency in milliseconds">
        {metrics.processed ? <div className={chart.chartBody}>
          <LineChart {...gridDefaults} h={204} data={metrics.series.map((point) => point.processed ? point : { ...point, p50: null, p95: null })}
            dataKey="day" aria-label="Daily p50 and p95 processing latency" withLegend legendProps={{ height: 24 }} connectNulls={false}
            series={[{ name: 'p50', color: 'var(--chart)' }, { name: 'p95', color: 'var(--chart-secondary)' }]}
            withDots={metrics.series.length === 1} valueFormatter={(value) => number(value) + ' ms'} xAxisProps={xAxisProps} yAxisProps={yAxisProps}
            lineChartProps={chartProps} curveType="linear" strokeWidth={2} lineProps={{ isAnimationActive: false }} />
        </div> : <Empty title="No processing latency samples" detail="Latency is recorded for successfully processed events." />}
      </Panel>
    </div>
    <div className={styles.metrics}>
      <MetricCard icon={IconCopy} title="Duplicate events" value={number(metrics.duplicates)} description="Duplicate deliveries detected" />
      <MetricCard icon={IconRefresh} title="Retries" value={number(metrics.retries)} description="Retry attempts recorded" />
      <MetricCard icon={IconMailExclamation} title="Dead-letter events" value={number(metrics.deadLetters)} description="Events sent to the dead-letter topic" />
      <MetricCard icon={IconAlertTriangle} title="Processing failures" value={number(metrics.failures)} description="Failed attempts, including retryable failures" />
    </div>
  </div>;
}
