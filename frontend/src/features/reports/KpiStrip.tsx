import type { ReportSummary } from '../../lib/types';
import { formatNumber } from '../../lib/format';
import { Skeleton } from '../../components/ui/Skeleton';

/**
 * The label of the one figure that describes the portal rather than a single report.
 *
 * Coupling the strip to a stat label is a small, deliberate compromise: the alternative was a
 * separate endpoint for portal-level totals, which is more surface for one number. If no report
 * publishes it, the strip falls back to the total record count rather than rendering a gap.
 */
const PORTAL_STAT_LABEL = 'Assignments';

/**
 * The summary band above the report list.
 *
 * One cell per report plus a portal-level figure — generic, so a fourth report adds a fourth cell
 * without touching this file. Rendered as one bordered strip divided by hairlines rather than as
 * separate floating tiles: it reads as a single summary line about the data, which is what it is.
 *
 * The dividers are a 1px grid gap over a border-coloured background, so they land correctly in
 * both axes at every breakpoint without any nth-child rules.
 */
export function KpiStrip({ reports }: { reports: ReportSummary[] }) {
  const portal = reports.flatMap((report) => report.stats).find((s) => s.label === PORTAL_STAT_LABEL);
  const totalRecords = reports.reduce((sum, report) => sum + report.rowCount, 0);

  return (
    <Strip>
      {reports.map((report) => (
        <Cell key={report.id} label={report.name} value={formatNumber(report.rowCount)} />
      ))}
      <Cell
        label={portal ? portal.label : 'Records'}
        value={portal ? portal.value : formatNumber(totalRecords)}
      />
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

function Cell({ label, value }: { label: string; value: string }) {
  return (
    <div className="bg-surface px-4 py-[13px]">
      <div className="font-mono text-[22px] leading-[1.15] font-semibold tracking-[-0.02em] tabular-nums">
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
