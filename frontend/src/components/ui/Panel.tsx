import { cn } from '../../lib/tone';

/**
 * A bordered surface. Every block of content on a page sits in one of these.
 *
 * `overflow-clip`, never `overflow-hidden`. Both clip child backgrounds to the rounded corners, but
 * `hidden` establishes a *scroll container* — and `position: sticky` anchors to its nearest
 * scroll-container ancestor rather than the viewport. With `hidden` here, the table's sticky header
 * silently stops tracking the app bar. `clip` does not create a scroll container, so sticky
 * descendants keep working.
 */
export function Panel({ children, className }: { children: React.ReactNode; className?: string }) {
  return (
    <div
      className={cn(
        'overflow-clip rounded-[5px] border border-border bg-surface shadow-[var(--shadow-card)]',
        className,
      )}
    >
      {children}
    </div>
  );
}

interface PanelHeaderProps {
  title: string;
  /** Secondary figure shown beside the title, e.g. "Showing 100 of 750". */
  count?: string;
  /** Right-aligned controls, typically a search field. */
  children?: React.ReactNode;
}

export function PanelHeader({ title, count, children }: PanelHeaderProps) {
  return (
    <div className="flex items-center gap-3 border-b border-border bg-surface-2 px-4 py-[11px]">
      <span className="flex-none text-[13px] font-semibold">{title}</span>
      {count ? (
        <span className="hidden font-mono text-[12px] text-faint tabular-nums sm:inline">
          {count}
        </span>
      ) : null}
      <span className="flex-1" />
      {children}
    </div>
  );
}
