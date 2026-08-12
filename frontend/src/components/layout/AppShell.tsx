import { Link, useMatch } from 'react-router-dom';
import { ThemeToggle } from '../ui/ThemeToggle';
import { useReports } from '../../hooks/useReports';

/**
 * The frame every page renders inside.
 *
 * Getting back to the landing page is covered three independent ways, because it is an explicit
 * requirement and one mechanism is not enough:
 *
 *  1. the wordmark is a link home, which is where people reflexively click;
 *  2. the "Reporting" crumb is a link whenever a report is open;
 *  3. the browser back button, which works because routes are real URLs.
 *
 * All of it lives in the sticky bar rather than in page flow, so it stays reachable 700 rows deep
 * without scrolling back to the top first.
 */
export function AppShell({ children }: { children: React.ReactNode }) {
  // `useMatch`, not `useParams`. This component renders *outside* <Routes>, and route params only
  // exist for components a matched route rendered — so `useParams()` here silently returns {} and
  // the breadcrumb never appears. `useMatch` works anywhere inside the router.
  const reportId = useMatch('/reports/:reportId')?.params.reportId;
  const { data: reports } = useReports();

  // Resolve the display name from cache, falling back to the URL segment while the list loads so
  // the crumb never flashes empty.
  const current = reportId ? (reports?.find((r) => r.id === reportId)?.name ?? reportId) : null;

  return (
    // Column flex at full viewport height, so the footer is pushed to the bottom on short pages
    // rather than the last panel running into the viewport edge with nothing after it.
    // Deliberately no overflow here: an overflow ancestor would become a scroll container and
    // detach the table's sticky header from the viewport.
    <div className="flex min-h-screen flex-col">
      {/* The height sits on <header> so its 1px bottom border is *inside* --appbar-h. With the
          height on the inner div instead, the bar occupies 61px while the table's sticky header
          offsets by 60px, leaving a sliver of the row above showing through it. */}
      <header className="sticky top-0 z-40 h-[var(--appbar-h)] border-b border-border bg-surface">
        <div className="mx-auto flex h-full min-w-0 max-w-[1180px] items-center gap-3 px-[22px]">
          <Link
            to="/"
            title="Back to reporting"
            className="flex-none rounded-[3px] px-1 py-[3px] text-[15px] font-bold
                       tracking-[0.1em] text-accent uppercase hover:bg-accent-soft"
          >
            Enfos Take&#8209;Home
          </Link>

          <span className="h-[17px] w-px flex-none bg-border-strong" aria-hidden="true" />

          {current ? (
            <Link
              to="/"
              className="rounded-[3px] px-1 py-[3px] text-[14px] text-muted
                         hover:bg-accent-soft hover:text-accent"
            >
              Reporting
            </Link>
          ) : (
            <span className="px-1 text-[14px] text-muted" aria-current="page">
              Reporting
            </span>
          )}

          {current ? (
            <>
              <span className="flex-none text-[14px] text-faint" aria-hidden="true">
                |
              </span>
              <span className="truncate text-[14px] font-semibold text-ink" aria-current="page">
                {current}
              </span>
            </>
          ) : null}

          <span className="flex-1" />
          <ThemeToggle />
        </div>
      </header>

      <main className="mx-auto w-full max-w-[1180px] flex-1 px-[22px] pb-10">{children}</main>

      <Footer />
    </div>
  );
}

/**
 * Closes the page off, and points a reviewer at the parts of the running system that are not the UI.
 *
 * The API console and health endpoint are served by the backend, so these are plain anchors rather
 * than router links — they leave the single-page app. Vite proxies both paths in development, and
 * nginx will do the same in the container.
 */
function Footer() {
  return (
    <footer className="mt-6 border-t border-border bg-surface-2">
      <div
        className="mx-auto flex max-w-[1180px] flex-wrap items-center gap-x-5 gap-y-2
                   px-[22px] py-[15px] text-[12px] text-faint"
      >
        <span>Enfos Take&#8209;Home &middot; Reporting Portal</span>
        <span className="hidden flex-1 sm:block" />
        <a
          href="/swagger-ui.html"
          target="_blank"
          rel="noreferrer"
          className="rounded-[3px] hover:text-accent hover:underline"
        >
          API docs
        </a>
        <a
          href="/v3/api-docs"
          target="_blank"
          rel="noreferrer"
          className="rounded-[3px] hover:text-accent hover:underline"
        >
          OpenAPI
        </a>
        <a
          href="/actuator/health"
          target="_blank"
          rel="noreferrer"
          className="rounded-[3px] hover:text-accent hover:underline"
        >
          Health
        </a>
      </div>
    </footer>
  );
}
