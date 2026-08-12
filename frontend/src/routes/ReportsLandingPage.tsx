import { useMemo, useState } from 'react';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { SearchInput } from '../components/ui/SearchInput';
import { Skeleton } from '../components/ui/Skeleton';
import { Button } from '../components/ui/Button';
import { EmptyState, ErrorState } from '../components/ui/States';
import { KpiStrip, KpiStripSkeleton } from '../features/reports/KpiStrip';
import { InsightPanels } from '../features/reports/InsightPanels';
import { ReportRow } from '../features/reports/ReportRow';
import { usePrefetchReport, useReports } from '../hooks/useReports';

/**
 * The reporting home.
 *
 * Search is client-side here, deliberately: the report list is a handful of already-fetched items,
 * so a round-trip per keystroke would be theatre. It matches name **and** description, which is a
 * superset of the specification's "by name" and stops three bare names making the feature look
 * pointless. Row-level filtering inside a report is a different problem and is server-side, because
 * the browser only holds the pages it has scrolled to.
 */
export function ReportsLandingPage() {
  const { data: reports, isPending, isError, error, refetch } = useReports();
  const prefetch = usePrefetchReport();
  const [query, setQuery] = useState('');

  const matches = useMemo(() => {
    const needle = query.trim().toLowerCase();
    if (!needle || !reports) {
      return reports ?? [];
    }
    return reports.filter(
      (report) =>
        report.name.toLowerCase().includes(needle) ||
        report.description.toLowerCase().includes(needle),
    );
  }, [reports, query]);

  return (
    <>
      <div className="py-[26px] pb-4">
        <h1 className="text-[21px] font-semibold tracking-[-0.014em] text-balance">Reporting</h1>
        <p className="mt-[3px] text-[13px] text-muted">
          Browse operational data across people, org structure and delivery.
        </p>
      </div>

      {isPending ? <KpiStripSkeleton /> : isError ? null : <KpiStrip reports={reports} />}

      {/* Additive: each panel renders nothing if its own data is unavailable, so browsing reports
          is never blocked by the insight band. */}
      {isError ? null : <InsightPanels />}

      <Panel className="mt-5">
        <PanelHeader
          title="Available reports"
          count={
            reports
              ? query
                ? `${matches.length} of ${reports.length}`
                : String(reports.length)
              : undefined
          }
        >
          <SearchInput
            value={query}
            onChange={setQuery}
            label="Search reports"
            placeholder="Search reports…"
            className="w-[150px] sm:w-[214px]"
          />
        </PanelHeader>

        {isPending ? (
          <ReportRowsSkeleton />
        ) : isError ? (
          <ErrorState error={error} onRetry={() => void refetch()} />
        ) : matches.length === 0 ? (
          <EmptyState
            title={`No reports match “${query}”`}
            detail="Try a different term, or clear the search."
            action={
              <Button variant="quiet" onClick={() => setQuery('')}>
                Clear search
              </Button>
            }
          />
        ) : (
          matches.map((report) => (
            <ReportRow key={report.id} report={report} onPrefetch={prefetch} />
          ))
        )}
      </Panel>
    </>
  );
}

function ReportRowsSkeleton() {
  return (
    <>
      {[0, 1, 2].map((i) => (
        <div
          key={i}
          className="grid grid-cols-[30px_1fr] items-start gap-4 border-t border-border px-4
                     py-[14px] first:border-t-0"
        >
          <Skeleton className="size-[30px] rounded-[5px]" />
          <div className="flex flex-col gap-2">
            <Skeleton className="h-[13px] w-32" />
            <Skeleton className="h-[11px] w-56" />
            <Skeleton className="h-[5px] w-[280px] max-w-full" />
          </div>
        </div>
      ))}
    </>
  );
}
