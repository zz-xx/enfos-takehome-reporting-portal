import { formatNumber } from '../../lib/format';

export interface MiniColumnItem {
  label: string;
  value: number;
  title?: string;
}

/**
 * A compact vertical column chart, for values along an ordered axis.
 *
 * Distinct from {@link MiniBars} by intent, not decoration: horizontal bars rank *unordered*
 * categories, where the ordering is the message. Columns keep an axis in its natural order — years
 * left to right — so the shape over time is readable. Using a ranked bar list here would sort the
 * years by size and destroy exactly the information the chart exists to show.
 *
 * One series, one hue, every column labelled beneath and valued above; no legend needed.
 */
export function MiniColumns({ items }: { items: MiniColumnItem[] }) {
  const max = Math.max(...items.map((item) => item.value), 1);

  return (
    <div className="flex items-end gap-[6px] px-4 pt-3 pb-4">
      {items.map((item) => (
        <div
          key={item.label}
          title={item.title ?? `${item.label} — ${formatNumber(item.value)}`}
          className="flex min-w-0 flex-1 flex-col items-center gap-[5px]"
        >
          <span className="font-mono text-[11px] font-semibold tabular-nums">
            {formatNumber(item.value)}
          </span>
          <span className="flex h-[62px] w-full items-end">
            <span
              className="w-full rounded-t-[4px] bg-accent"
              style={{ height: `${Math.max(3, (item.value / max) * 100)}%` }}
            />
          </span>
          <span className="w-full truncate text-center text-[11px] text-muted">{item.label}</span>
        </div>
      ))}
    </div>
  );
}

/** Placeholder with matching geometry, so the row does not resize when data lands. */
export function MiniColumnsSkeleton({ columns = 6 }: { columns?: number }) {
  return (
    <div className="flex items-end gap-[6px] px-4 pt-3 pb-4">
      {Array.from({ length: columns }, (_, i) => (
        <div key={i} className="flex flex-1 flex-col items-center gap-[5px]">
          <span className="h-[11px] w-5 animate-pulse rounded-[3px] bg-track" />
          <span className="flex h-[62px] w-full items-end">
            <span
              className="w-full animate-pulse rounded-t-[4px] bg-track"
              style={{ height: `${30 + ((i * 17) % 60)}%` }}
            />
          </span>
          <span className="h-[11px] w-7 animate-pulse rounded-[3px] bg-track" />
        </div>
      ))}
    </div>
  );
}
