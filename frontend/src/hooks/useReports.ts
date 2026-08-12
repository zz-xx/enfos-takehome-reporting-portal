import { useCallback, useMemo } from 'react';
import { keepPreviousData, useInfiniteQuery, useQuery, useQueryClient } from '@tanstack/react-query';
import { fetchReportPage, fetchReports } from '../lib/api';
import type { ReportEnvelope, ReportRow } from '../lib/types';

/**
 * Query keys in one place.
 *
 * Centralised so that prefetching, invalidation and the queries themselves cannot disagree about
 * what identifies a cache entry — a mismatched key is a silent cache miss, not an error.
 */
export const reportKeys = {
  all: ['reports'] as const,
  list: () => [...reportKeys.all, 'list'] as const,
  rows: (reportId: string, query: string) => [...reportKeys.all, 'rows', reportId, query] as const,
  snapshot: (reportId: string, size: number) =>
    [...reportKeys.all, 'snapshot', reportId, size] as const,
};

/** Metadata for every available report — backs the landing page. */
export function useReports() {
  return useQuery({
    queryKey: reportKeys.list(),
    queryFn: ({ signal }) => fetchReports(signal),
    select: (envelope) => envelope.data,
    staleTime: 60_000,
  });
}

/**
 * One report's rows, loaded a page at a time.
 *
 * The page cursor comes straight from `meta.hasNext`, which the server supplies. Deriving it on the
 * client from `total`, `page` and `size` is where infinite scroll usually acquires an off-by-one
 * that only appears on exact page boundaries.
 *
 * Changing `query` changes the query key, so React Query starts a fresh cache entry at page 0 and
 * cancels the in-flight request for the previous term. That is the "reset to page 0 when the filter
 * changes" rule, and it is enforced by the cache rather than by remembering to call something.
 */
export function useReportRows<T extends ReportRow>(reportId: string, query: string) {
  const result = useInfiniteQuery({
    queryKey: reportKeys.rows(reportId, query),
    queryFn: ({ pageParam, signal }) => fetchReportPage<T>(reportId, pageParam, query, signal),
    initialPageParam: 0,
    getNextPageParam: (lastPage: ReportEnvelope<T>) =>
      lastPage.meta.hasNext ? lastPage.meta.page + 1 : undefined,
    staleTime: 30_000,
    // Keep the previous term's rows on screen while the new ones load. Without this, every
    // debounced keystroke is a brand-new query key, so `data` is briefly undefined and the table
    // collapses to a skeleton and back on each letter typed.
    placeholderData: keepPreviousData,
  });

  const rows = useMemo(
    () => result.data?.pages.flatMap((page) => page.data) ?? [],
    [result.data],
  );

  /** Total matching the current filter, not the size of the whole report. */
  const total = result.data?.pages[0]?.meta.total ?? 0;

  return { ...result, rows, total };
}

/**
 * Fetches a whole small report in one request, for charting.
 *
 * A chart needs the entire set — the first 50 of 120 projects is a biased sample, not a
 * distribution. This deliberately uses its own key namespace rather than sharing one with
 * {@link useReportRows}, so the table's paginated cache is left completely untouched.
 *
 * Only appropriate for reports small enough to arrive in a single page; the API caps `size` at 200.
 *
 * @param reportId which report to read
 * @param size     page size, which must exceed the report's row count
 */
export function useReportSnapshot<T extends ReportRow>(reportId: string, size: number) {
  const result = useQuery({
    queryKey: reportKeys.snapshot(reportId, size),
    queryFn: ({ signal }) => fetchReportPage<T>(reportId, 0, '', signal, size),
    staleTime: 60_000,
  });

  return { ...result, rows: result.data?.data ?? [] };
}

/**
 * Warms a report's first page.
 *
 * Called on hover and focus of a report row, so that by the time the click lands the data is
 * usually already in cache and the table renders immediately. Costs nothing when unused — React
 * Query drops the entry after its normal garbage-collection window.
 */
export function usePrefetchReport() {
  const client = useQueryClient();

  return useCallback(
    (reportId: string) => {
      void client.prefetchInfiniteQuery({
        queryKey: reportKeys.rows(reportId, ''),
        queryFn: ({ pageParam, signal }) =>
          fetchReportPage<ReportRow>(reportId, pageParam as number, '', signal),
        initialPageParam: 0,
      });
    },
    [client],
  );
}
