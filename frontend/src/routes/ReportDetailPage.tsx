import { useCallback, useEffect, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { SearchInput } from '../components/ui/SearchInput';
import { Button } from '../components/ui/Button';
import { EmptyState, ErrorState } from '../components/ui/States';
import { DataTable, DataTableSkeleton } from '../features/reports/DataTable';
import { DataCardList } from '../features/reports/DataCardList';
import { RowDetailPanel } from '../features/reports/RowDetailPanel';
import { LoadMoreSentinel } from '../features/reports/LoadMoreSentinel';
import { tableConfigFor } from '../features/reports/columns';
import { useReportRows, useReports } from '../hooks/useReports';
import { useDebouncedValue } from '../hooks/useDebouncedValue';
import { useMediaQuery } from '../hooks/useMediaQuery';
import { formatNumber } from '../lib/format';
import type { ReportRow } from '../lib/types';

/**
 * A report's table view.
 *
 * The filter lives in the URL (`/reports/users?q=alice`) rather than in component state. That makes
 * a filtered view shareable, survive a refresh, and behave correctly under the back button — none
 * of which `useState` would give. The input keeps its own draft value so typing stays instant; only
 * the debounced value reaches the URL and the query.
 */
export function ReportDetailPage() {
  const { reportId = '' } = useParams();
  const { data: reports } = useReports();
  const config = tableConfigFor(reportId);
  const isCompact = useMediaQuery('(max-width: 767px)');

  const [searchParams, setSearchParams] = useSearchParams();
  const [draft, setDraft] = useState(() => searchParams.get('q') ?? '');
  const query = useDebouncedValue(draft, 300);

  // Re-seed the input when the report changes, so the filter does not leak between reports.
  useEffect(() => {
    setDraft(new URLSearchParams(window.location.search).get('q') ?? '');
  }, [reportId]);

  // Publish the settled value to the URL. `replace` keeps each keystroke out of the history stack,
  // so one press of Back leaves the report rather than replaying the search letter by letter.
  useEffect(() => {
    setSearchParams(
      (current) => {
        const next = new URLSearchParams(current);
        if (query) {
          next.set('q', query);
        } else {
          next.delete('q');
        }
        return next;
      },
      { replace: true },
    );
  }, [query, setSearchParams]);

  const {
    rows,
    total,
    isPending,
    isError,
    error,
    refetch,
    hasNextPage,
    isFetchingNextPage,
    fetchNextPage,
    isPlaceholderData,
  } = useReportRows<ReportRow>(reportId, query);

  const [selected, setSelected] = useState<ReportRow | null>(null);
  const closeDetail = useCallback(() => setSelected(null), []);
  const loadMore = useCallback(() => void fetchNextPage(), [fetchNextPage]);

  const report = reports?.find((candidate) => candidate.id === reportId);

  return (
    <>
      <div className="py-[26px] pb-4">
        <h1 className="text-[21px] font-semibold tracking-[-0.014em] text-balance">
          {report?.name ?? reportId}
        </h1>
        <p className="mt-[3px] text-[13px] text-muted">{report?.description ?? ' '}</p>
      </div>

      <Panel>
        <PanelHeader
          title="Rows"
          count={isPending ? undefined : `Showing ${formatNumber(rows.length)} of ${formatNumber(total)}`}
        >
          <SearchInput
            value={draft}
            onChange={setDraft}
            label={`Filter ${report?.name ?? 'report'} rows`}
            placeholder="Filter rows…"
            className="w-[150px] sm:w-[214px]"
          />
        </PanelHeader>

        {!config ? (
          <EmptyState
            title="No table layout for this report"
            detail={`The API may know “${reportId}”, but this build has no column configuration for it.`}
          />
        ) : isError ? (
          <ErrorState error={error} onRetry={() => void refetch()} />
        ) : isPending ? (
          <DataTableSkeleton config={config} />
        ) : rows.length === 0 ? (
          <EmptyState
            title={query ? `No rows match “${query}”` : 'This report has no rows'}
            detail={query ? 'Try a different term, or clear the filter.' : undefined}
            action={
              query ? (
                <Button variant="quiet" onClick={() => setDraft('')}>
                  Clear filter
                </Button>
              ) : undefined
            }
          />
        ) : (
          <>
            {/* Dimmed while a new filter's results are in flight — the previous rows stay on
                screen rather than collapsing to a skeleton on every keystroke. */}
            <div className={isPlaceholderData ? 'opacity-60 transition-opacity' : undefined}>
              {isCompact ? (
                <DataCardList config={config} rows={rows} onRowClick={setSelected} />
              ) : (
                <DataTable config={config} rows={rows} onRowClick={setSelected} />
              )}
            </div>

            <LoadMoreSentinel
              hasMore={hasNextPage}
              isLoadingMore={isFetchingNextPage}
              loadedCount={rows.length}
              totalCount={total}
              onLoadMore={loadMore}
            />
          </>
        )}
      </Panel>

      <p className="py-5 text-[12px] text-faint">
        Rows load automatically as you scroll. Click any row for its full detail.
      </p>

      {config ? <RowDetailPanel config={config} row={selected} onClose={closeDetail} /> : null}
    </>
  );
}
