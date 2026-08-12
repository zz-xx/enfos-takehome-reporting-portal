import type { ProblemDetail, ReportEnvelope, ReportSummary } from './types';

/** Rows requested per page. The backend caps `size` at 200. */
export const PAGE_SIZE = 50;

/**
 * A failed request, carrying the parsed RFC 7807 body when the server sent one.
 *
 * Holding the status separately is what lets the retry policy distinguish "the server is having a
 * moment" from "this request will never succeed" — see the QueryClient defaults.
 */
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly problem: ProblemDetail | null,
    message: string,
  ) {
    super(message);
    this.name = 'ApiError';
  }

  /** Ids that would have worked, when the failure was an unknown report. */
  get availableReports(): string[] | undefined {
    return this.problem?.availableReports;
  }
}

/**
 * Performs a JSON GET against the API.
 *
 * Paths are relative on purpose: both the Vite dev server and the production nginx container proxy
 * `/api/*` to the backend, so requests are same-origin in every environment and no CORS
 * configuration exists anywhere in the project.
 *
 * @param path   absolute path beginning `/api`
 * @param signal abort signal, supplied by React Query so a superseded request is cancelled
 */
export async function apiGet<T>(path: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(path, {
    signal,
    headers: { Accept: 'application/json' },
  });

  if (!response.ok) {
    let problem: ProblemDetail | null = null;
    try {
      problem = (await response.json()) as ProblemDetail;
    } catch {
      // Not every failure carries a problem+json body — a proxy 502, for instance.
    }
    throw new ApiError(
      response.status,
      problem,
      problem?.detail ?? problem?.title ?? `Request failed with status ${response.status}`,
    );
  }

  return (await response.json()) as T;
}

/** `GET /api/reports` — metadata for the landing page. */
export function fetchReports(signal?: AbortSignal): Promise<ReportEnvelope<ReportSummary>> {
  return apiGet<ReportEnvelope<ReportSummary>>('/api/reports', signal);
}

/**
 * `GET /api/reports/{id}` — one page of rows.
 *
 * @param reportId which report to read
 * @param page     zero-based page index
 * @param query    optional filter; omitted from the URL when blank
 */
export function fetchReportPage<T>(
  reportId: string,
  page: number,
  query: string,
  signal?: AbortSignal,
  size: number = PAGE_SIZE,
): Promise<ReportEnvelope<T>> {
  const params = new URLSearchParams({ page: String(page), size: String(size) });
  const trimmed = query.trim();
  if (trimmed) {
    params.set('q', trimmed);
  }
  return apiGet<ReportEnvelope<T>>(`/api/reports/${encodeURIComponent(reportId)}?${params}`, signal);
}
