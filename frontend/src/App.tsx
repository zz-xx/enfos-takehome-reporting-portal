import { Badge } from './components/ui/Badge';
import { ErrorState } from './components/ui/States';
import { Skeleton } from './components/ui/Skeleton';
import { ThemeToggle } from './components/ui/ThemeToggle';
import { useReports } from './hooks/useReports';
import { formatNumber, formatRelative } from './lib/format';

/**
 * Stage 6 shell.
 *
 * Deliberately plain: its job is to prove the foundations are wired — tokens resolve, the theme
 * toggle works in both directions, the proxy reaches the API, the envelope parses, and the loading
 * and error states render. The real landing page and table views replace this next.
 */
export function App() {
  const { data: reports, isPending, isError, error, refetch } = useReports();

  return (
    <>
      <header className="sticky top-0 z-40 border-b border-border bg-surface">
        <div className="mx-auto flex h-[52px] max-w-[1180px] items-center gap-3 px-[22px]">
          <span className="text-[12px] font-bold tracking-[0.16em] text-accent uppercase">
            Enfos
          </span>
          <span className="h-[15px] w-px bg-border-strong" />
          <span className="text-[13px] text-muted">Reporting</span>
          <span className="flex-1" />
          <ThemeToggle />
        </div>
      </header>

      <main className="mx-auto max-w-[1180px] px-[22px]">
        <div className="py-6">
          <h1 className="text-[21px] font-semibold tracking-[-0.014em]">Reporting</h1>
          <p className="mt-1 text-[13px] text-muted">
            Foundations check — tokens, theme, API layer and query client.
          </p>
        </div>

        <div className="overflow-hidden rounded-[5px] border border-border bg-surface shadow-[var(--shadow-card)]">
          {isPending ? (
            <div className="flex flex-col gap-3 p-4">
              <Skeleton className="h-3 w-40" />
              <Skeleton className="h-3 w-64" />
              <Skeleton className="h-3 w-52" />
            </div>
          ) : isError ? (
            <ErrorState error={error} onRetry={() => void refetch()} />
          ) : (
            reports.map((report) => (
              <section key={report.id} className="border-t border-border p-4 first:border-t-0">
                <div className="flex flex-wrap items-baseline gap-x-3 gap-y-1">
                  <h2 className="text-[14px] font-semibold">{report.name}</h2>
                  <span className="text-[12.5px] text-muted">{report.description}</span>
                  <span className="font-mono text-[11.5px] text-faint tabular-nums">
                    {formatNumber(report.rowCount)} rows · updated{' '}
                    <span title={report.lastUpdated}>{formatRelative(report.lastUpdated)}</span>
                  </span>
                </div>
                <div className="mt-2 flex flex-wrap gap-2">
                  {report.stats.map((stat) => (
                    <Badge key={stat.label} tone={stat.tone}>
                      {stat.label} {stat.value}
                    </Badge>
                  ))}
                </div>
              </section>
            ))
          )}
        </div>

        <p className="py-6 text-[12px] text-faint">
          Backend must be running on <code className="font-mono text-muted">:8080</code>; Vite
          proxies <code className="font-mono text-muted">/api</code> to it.
        </p>
      </main>
    </>
  );
}
