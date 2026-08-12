import { Link, useParams } from 'react-router-dom';
import { ThemeToggle } from '../ui/ThemeToggle';
import { useReports } from '../../hooks/useReports';

/**
 * The frame every page renders inside.
 *
 * The breadcrumb lives in the sticky bar rather than in page flow, which matters once a report is
 * 700 rows deep: the way back to the dashboard has to be reachable without scrolling to the top
 * first. The browser back button works too, because routes are real URLs — this is the explicit
 * control, not the only one.
 */
export function AppShell({ children }: { children: React.ReactNode }) {
  const { reportId } = useParams();
  const { data: reports } = useReports();

  // Resolve the display name from cache. Falls back to the URL segment while the list is still
  // loading, so the crumb never flashes empty.
  const current = reportId ? (reports?.find((r) => r.id === reportId)?.name ?? reportId) : null;

  return (
    <>
      <header className="sticky top-0 z-40 border-b border-border bg-surface">
        <div className="mx-auto flex h-[52px] min-w-0 max-w-[1180px] items-center gap-[11px] px-[22px]">
          <span className="flex-none text-[12px] font-bold tracking-[0.16em] text-accent uppercase">
            Enfos
          </span>
          <span className="h-[15px] w-px flex-none bg-border-strong" />

          {current ? (
            <Link
              to="/"
              className="-ml-1 inline-flex items-center gap-[5px] rounded-[3px] px-1 py-[2px]
                         text-[13px] text-muted hover:bg-accent-soft hover:text-accent"
            >
              <svg
                width="13"
                height="13"
                viewBox="0 0 24 24"
                fill="none"
                stroke="currentColor"
                strokeWidth="2.2"
                strokeLinecap="round"
                strokeLinejoin="round"
                aria-hidden="true"
              >
                <path d="M15 19 8 12l7-7" />
              </svg>
              Reporting
            </Link>
          ) : (
            <span className="px-1 text-[13px] text-muted" aria-current="page">
              Reporting
            </span>
          )}

          {current ? (
            <>
              <span className="text-[13px] text-faint">/</span>
              <span className="truncate text-[13px] font-semibold text-ink">{current}</span>
            </>
          ) : null}

          <span className="flex-1" />
          <ThemeToggle />
        </div>
      </header>

      <main className="mx-auto max-w-[1180px] px-[22px]">{children}</main>
    </>
  );
}
