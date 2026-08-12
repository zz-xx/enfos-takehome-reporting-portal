import type { StatTone } from '../../lib/types';
import { formatNumber } from '../../lib/format';
import { cn, TONE_DOT } from '../../lib/tone';

export interface MiniBarItem {
  label: string;
  value: number;
  /** Semantic colour. Omitted means the neutral accent, used for single-series charts. */
  tone?: StatTone;
  title?: string;
}

/**
 * A compact ranked bar list.
 *
 * Every bar carries its own name and value as text, so identity never depends on colour — which is
 * what makes it safe to tint bars by semantic tone here. The earlier stacked-bar idea failed
 * exactly this test: adjacent segments in a stack have no labels of their own, so they must be
 * distinguishable by colour alone, and four status hues could not reliably be.
 *
 * A single series needs no legend; the panel title names it.
 */
export function MiniBars({ items, max }: { items: MiniBarItem[]; max: number }) {
  const scale = max > 0 ? max : 1;

  return (
    <div className="flex flex-col gap-[7px] p-4">
      {items.map((item) => (
        <div
          key={item.label}
          title={item.title ?? `${item.label} — ${formatNumber(item.value)}`}
          className="grid grid-cols-[minmax(62px,86px)_1fr_38px] items-center gap-[10px]"
        >
          <span className="truncate text-[12.5px] text-muted">{item.label}</span>
          <span className="flex h-[7px] overflow-hidden rounded-[4px] bg-track">
            <span
              className={cn('rounded-[4px]', item.tone ? TONE_DOT[item.tone] : 'bg-accent')}
              style={{ width: `${Math.max(1.5, (item.value / scale) * 100)}%` }}
            />
          </span>
          <span className="text-right font-mono text-[12px] font-semibold tabular-nums">
            {formatNumber(item.value)}
          </span>
        </div>
      ))}
    </div>
  );
}

/** Placeholder with matching geometry, so the row does not resize when data lands. */
export function MiniBarsSkeleton({ rows = 5 }: { rows?: number }) {
  return (
    <div className="flex flex-col gap-[7px] p-4">
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} className="grid grid-cols-[minmax(62px,86px)_1fr_38px] items-center gap-[10px]">
          <span className="h-[11px] animate-pulse rounded-[3px] bg-track" />
          <span className="h-[7px] animate-pulse rounded-[4px] bg-track" />
          <span className="h-[11px] animate-pulse rounded-[3px] bg-track" />
        </div>
      ))}
    </div>
  );
}
