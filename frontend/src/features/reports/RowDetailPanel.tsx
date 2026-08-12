import { useEffect, useRef } from 'react';
import type { ReportTableConfig } from './columns';

interface RowDetailPanelProps<T> {
  config: ReportTableConfig<T>;
  row: T | null;
  onClose: () => void;
}

/**
 * A slide-over showing every field of one row.
 *
 * Costs no endpoint — the row is already in memory from the page that rendered it — and it quietly
 * solves whatever the table had to truncate or drop at narrower widths.
 *
 * Reads the same column definitions as both presenters, so a new column appears here automatically.
 */
export function RowDetailPanel<T>({ config, row, onClose }: RowDetailPanelProps<T>) {
  const closeRef = useRef<HTMLButtonElement>(null);
  const restoreFocusTo = useRef<Element | null>(null);

  useEffect(() => {
    if (!row) {
      return;
    }
    restoreFocusTo.current = document.activeElement;
    closeRef.current?.focus();

    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    document.addEventListener('keydown', onKeyDown);

    // Stop the page behind the panel scrolling while it is open.
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = 'hidden';

    return () => {
      document.removeEventListener('keydown', onKeyDown);
      document.body.style.overflow = previousOverflow;
      // Returning focus to whatever opened the panel keeps keyboard navigation continuous.
      (restoreFocusTo.current as HTMLElement | null)?.focus?.();
    };
  }, [row, onClose]);

  if (!row) {
    return null;
  }

  const primary = config.columns.find((column) => column.primary);
  const title = primary?.text?.(row) ?? 'Details';

  return (
    <div className="fixed inset-0 z-50 flex justify-end">
      <div
        className="absolute inset-0 bg-black/25"
        onClick={onClose}
        aria-hidden="true"
      />

      <aside
        role="dialog"
        aria-modal="true"
        aria-label={title}
        className="relative flex h-full w-full max-w-[420px] flex-col border-l border-border
                   bg-surface shadow-[var(--shadow-card)]"
      >
        <header className="flex items-center gap-3 border-b border-border bg-surface-2 px-4 py-3">
          <h2 className="min-w-0 flex-1 truncate text-[14px] font-semibold">{title}</h2>
          <button
            ref={closeRef}
            type="button"
            onClick={onClose}
            aria-label="Close details"
            className="inline-flex size-[28px] flex-none cursor-pointer items-center justify-center
                       rounded-[5px] border border-border bg-surface text-muted
                       hover:bg-surface-hover hover:text-ink"
          >
            <svg
              width="14"
              height="14"
              viewBox="0 0 24 24"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinecap="round"
              aria-hidden="true"
            >
              <path d="M6 6l12 12M18 6 6 18" />
            </svg>
          </button>
        </header>

        <dl className="flex-1 overflow-y-auto p-4">
          {config.columns.map((column) => (
            <div key={column.key} className="border-b border-border py-[10px] last:border-b-0">
              <dt className="text-[10.5px] font-semibold tracking-[0.09em] text-faint uppercase">
                {column.header}
              </dt>
              <dd className="mt-[3px] text-[13.5px]">{column.render(row)}</dd>
            </div>
          ))}
        </dl>
      </aside>
    </div>
  );
}
