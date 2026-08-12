import { Link } from 'react-router-dom';
import type { ReportStat, ReportSummary } from '../../lib/types';
import { formatNumber, formatRelative } from '../../lib/format';
import { cn, TONE_DOT } from '../../lib/tone';
import { ReportIcon } from './reportIcons';

/**
 * Finds a headline proportion to draw as a bar, if the report has one.
 *
 * The rule is generic: a report's first `GOOD` figure, when it is a plain number, is shown as a
 * share of the row count. Users yields "613 of 750 active" and Projects "39 of 120 active", while
 * Departments' `GOOD` figure is the composite `"Engineering · 143"`, which is not a number, so it
 * gets no bar. No per-report special-casing, and a fourth report inherits the behaviour.
 *
 * A single hue on a neutral track, rather than a stacked multi-colour bar: adjacent segments in a
 * stacked bar have to be distinguishable without labels, which four status colours cannot reliably
 * be. The bar answers one question and the figures below it carry the detail, each beside its own
 * word.
 */
function headlineProportion(report: ReportSummary): { stat: ReportStat; percent: number } | null {
  const good = report.stats.find((stat) => stat.tone === 'GOOD');
  if (!good || report.rowCount === 0) {
    return null;
  }
  const value = Number(good.value.replace(/,/g, ''));
  if (!Number.isFinite(value)) {
    return null;
  }
  return { stat: good, percent: Math.min(100, (value / report.rowCount) * 100) };
}

interface ReportRowProps {
  report: ReportSummary;
  /** Warms the first page so the click feels instant. */
  onPrefetch: (reportId: string) => void;
}

export function ReportRow({ report, onPrefetch }: ReportRowProps) {
  const proportion = headlineProportion(report);
  const warm = () => onPrefetch(report.id);

  return (
    <Link
      to={`/reports/${report.id}`}
      onMouseEnter={warm}
      onFocus={warm}
      className="group grid grid-cols-[30px_1fr_auto] items-start gap-4 border-t border-border
                 bg-surface px-4 py-[14px] first:border-t-0 hover:bg-surface-hover
                 md:grid-cols-[30px_minmax(184px,250px)_1fr_auto]"
    >
      <span
        className="grid size-[30px] place-items-center rounded-[5px] border border-border
                   bg-accent-soft text-accent"
      >
        <ReportIcon reportId={report.id} />
      </span>

      <span className="min-w-0">
        <span className="block text-[14px] font-semibold tracking-[-0.005em]">{report.name}</span>
        <span className="mt-px block text-[12.5px] text-muted">{report.description}</span>
        <span className="mt-[5px] block font-mono text-[11.5px] text-faint tabular-nums">
          {formatNumber(report.rowCount)} rows &middot; updated{' '}
          <span title={report.lastUpdated}>{formatRelative(report.lastUpdated)}</span>
        </span>
      </span>

      <span className="col-span-2 min-w-0 pt-px md:col-span-1">
        {proportion ? (
          <span
            role="img"
            aria-label={`${proportion.stat.value} of ${report.rowCount} ${proportion.stat.label.toLowerCase()}`}
            className="mb-2 flex h-[5px] max-w-[420px] overflow-hidden rounded-[3px] bg-track"
          >
            <span
              className="rounded-[3px] bg-good"
              style={{ width: `${proportion.percent.toFixed(1)}%` }}
            />
          </span>
        ) : null}

        <span className="flex flex-wrap gap-x-4 gap-y-1">
          {report.stats.map((stat) => (
            <span key={stat.label} className="inline-flex items-baseline gap-[6px] text-[12.5px]">
              <span className={cn('size-[7px] flex-none self-center rounded-full', TONE_DOT[stat.tone])} />
              <span className="text-muted">{stat.label}</span>
              <span className="font-mono font-semibold tabular-nums">{stat.value}</span>
            </span>
          ))}
        </span>
      </span>

      <svg
        width="15"
        height="15"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="2"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
        className="col-start-3 row-start-1 self-center text-faint transition-[transform,color]
                   group-hover:translate-x-[2px] group-hover:text-accent md:col-start-4"
      >
        <path d="m9 5 7 7-7 7" />
      </svg>
    </Link>
  );
}
