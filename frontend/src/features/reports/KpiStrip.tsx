import type { ReportSummary } from '../../lib/types';
import { formatNumber, formatRelative } from '../../lib/format';
import { Skeleton } from '../../components/ui/Skeleton';

/**
 * The summary band above the report list.
 *
 * One cell per report plus a freshness cell — generic, so a fourth report adds a fourth figure
 * without touching this file. Rendered as one bordered strip divided by hairlines rather than as
 * separate floating tiles: it reads as a single summary line about the data, which is what it is.
 *
 * The dividers are a 1px grid gap over a border-coloured background, so they land correctly in
 * both axes at every breakpoint without any nth-child rules.
 *
 * Freshness sits here rather than on each row because all three reports share one generation
 * timestamp; repeating it per row would be noise.
 */
export function KpiStrip({ reports }: { reports: ReportSummary[] }) {
  const updated = reports[0]?.lastUpdated;

  return (
    <Strip>
      {reports.map((report) => (
        <Cell key={report.id} label={report.name} value={formatNumber(report.rowCount)} />
      ))}
      <Cell label="Updated" value={updated ? formatRelative(updated) : '—'} title={updated} small />
    </Strip>
  );
}

function Strip({ children }: { children: React.ReactNode }) {
  return (
    <div
      className="grid grid-cols-2 gap-px overflow-hidden rounded-[5px] border border-border
                 bg-border shadow-[var(--shadow-card)] sm:grid-cols-4"
    >
      {children}
    </div>
  );
}

function Cell({
  label,
  value,
  title,
  small,
}: {
  label: string;
  value: string;
  title?: string;
  small?: boolean;
}) {
  return (
    <div className="bg-surface px-4 py-[13px]">
      <div
        className={`font-mono font-semibold tracking-[-0.02em] tabular-nums ${
          small ? 'text-[15px] leading-[1.65]' : 'text-[22px] leading-[1.15]'
        }`}
        title={title}
      >
        {value}
      </div>
      <span className="mt-[3px] block text-[10.5px] font-semibold tracking-[0.09em] text-faint uppercase">
        {label}
      </span>
    </div>
  );
}

/** Placeholder with the same geometry, so nothing shifts when the real figures land. */
export function KpiStripSkeleton() {
  return (
    <Strip>
      {[0, 1, 2, 3].map((i) => (
        <div key={i} className="bg-surface px-4 py-[13px]">
          <Skeleton className="h-[22px] w-16" />
          <Skeleton className="mt-2 h-[10px] w-20" />
        </div>
      ))}
    </Strip>
  );
}
