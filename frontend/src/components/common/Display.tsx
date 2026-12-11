import { Paper, Text, Title } from '@mantine/core';
import { IconInbox, IconTrendingDown, IconTrendingUp, type TablerIcon } from '@tabler/icons-react';
import type { ReactNode } from 'react';
import styles from './Display.module.css';

export function Panel({ title, description, action, children, className }: {
  title?: string; description?: string; action?: ReactNode; children: ReactNode; className?: string;
}) {
  return <Paper component="section" className={styles.panel + (className ? ' ' + className : '')}>
    {title && <div className={styles.panelHeader}>
      <div>
        <Title order={2} className={styles.panelTitle}>{title}</Title>
        {description && <Text className={styles.description}>{description}</Text>}
      </div>
      {action}
    </div>}
    {children}
  </Paper>;
}

export function Empty({ title = 'No matching records', detail = 'Try a different search or filter.', compact = false }: {
  title?: string; detail?: string; compact?: boolean;
}) {
  return <div className={styles.empty} data-compact={compact || undefined}>
    <span className={styles.emptyIcon}><IconInbox size={20} stroke={1.55} /></span>
    <Text fw={650} size="sm">{title}</Text>
    <Text size="sm" c="dimmed">{detail}</Text>
  </div>;
}

export function MetricCard({ icon: Icon, title, value, unit, description, change, primary = false }: {
  title: string; value: string; unit?: string; description: string; change?: number;
  primary?: boolean; icon: TablerIcon;
}) {
  const changeLabel = change === undefined ? '' : (change > 0 ? '+' : '') + change.toFixed(1) + '%';
  const Trend = change !== undefined && change < 0 ? IconTrendingDown : IconTrendingUp;
  return <section className={styles.metric} data-primary={primary || undefined}>
    <Title order={2} className={styles.metricTitle}>
      <span className={styles.metricIcon}><Icon size={16} stroke={1.8} aria-hidden /></span>{title}
    </Title>
    <div className={styles.metricValue}><span key={value} className={styles.figure}>{value}</span>{unit && <span className={styles.metricUnit}>{unit}</span>}</div>
    <div className={styles.metricFoot}>{changeLabel && <span className={styles.metricChange}>{!!change && <Trend size={14} aria-hidden />}{changeLabel}</span>}<span>{description}</span></div>
  </section>;
}

export function DetailRows({ entries }: { entries: { label: string; value: ReactNode }[] }) {
  return <dl className={styles.details}>
    {entries.map(({ label, value }) => <div key={label}>
      <dt>{label}</dt><dd>{value}</dd>
    </div>)}
  </dl>;
}

export function ServiceDot({ color }: { color: string }) {
  return <span className={styles.dot} style={{ backgroundColor: color }} aria-hidden />;
}
