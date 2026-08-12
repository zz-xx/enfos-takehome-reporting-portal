import { ApiError } from '../../lib/api';
import { Button } from './Button';

interface EmptyStateProps {
  title: string;
  detail?: string;
  action?: React.ReactNode;
}

/** Shown when a request succeeded but matched nothing. Distinct from an error, and says so. */
export function EmptyState({ title, detail, action }: EmptyStateProps) {
  return (
    <div className="px-4 py-11 text-center">
      <p className="text-[13.5px] font-semibold">{title}</p>
      {detail ? <p className="mt-1 text-[13px] text-muted">{detail}</p> : null}
      {action ? <div className="mt-4">{action}</div> : null}
    </div>
  );
}

interface ErrorStateProps {
  error: unknown;
  onRetry?: () => void;
}

/**
 * Shown when a request failed.
 *
 * Reads the RFC 7807 body the backend sends, so the message is specific rather than "something went
 * wrong". A 404 for an unknown report also carries `availableReports`, which turns a dead end into
 * a list of things that would have worked.
 */
export function ErrorState({ error, onRetry }: ErrorStateProps) {
  const apiError = error instanceof ApiError ? error : null;
  const title = apiError?.problem?.title ?? 'Could not load this data';
  const detail =
    apiError?.message ??
    (error instanceof Error ? error.message : 'An unexpected error occurred.');
  const available = apiError?.availableReports;

  return (
    <div role="alert" className="px-4 py-11 text-center">
      <p className="text-[13.5px] font-semibold">{title}</p>
      <p className="mt-1 text-[13px] text-muted">{detail}</p>

      {available?.length ? (
        <p className="mt-2 text-[13px] text-muted">
          Available reports: <span className="font-medium text-ink">{available.join(', ')}</span>
        </p>
      ) : null}

      {onRetry ? (
        <div className="mt-4">
          <Button onClick={onRetry}>Try again</Button>
        </div>
      ) : null}
    </div>
  );
}
