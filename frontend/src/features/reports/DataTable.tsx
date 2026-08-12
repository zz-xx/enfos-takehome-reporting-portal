import { cn } from '../../lib/tone';
import { PRIORITY_CLASS, type ColumnDef, type ReportTableConfig } from './columns';

interface DataTableProps<T> {
  config: ReportTableConfig<T>;
  rows: T[];
  onRowClick: (row: T) => void;
}

/**
 * The desktop presenter.
 *
 * Knows nothing about reports — it renders whatever column definitions it is handed, which is why
 * one component serves all three and would serve a fourth.
 *
 * `table-layout: fixed` with declared widths is load-bearing rather than cosmetic. With automatic
 * layout, `white-space: nowrap` across eight columns pushes the table's minimum content width past
 * its container and it visibly overflows the panel. Fixed layout plus per-cell truncation means the
 * table can never exceed its container regardless of how long a value is — and row heights stay
 * uniform, which is what makes a long list scannable.
 */
export function DataTable<T>({ config, rows, onRowClick }: DataTableProps<T>) {
  return (
    <table className="w-full table-fixed border-separate border-spacing-0">
      <thead>
        <tr>
          {config.columns.map((column) => (
            <th
              key={column.key}
              scope="col"
              style={{ width: `${column.width}%` }}
              className={cn(
                // Sticks below the 52px app bar, so headers stay readable 700 rows deep.
                'sticky top-[var(--appbar-h)] z-20 truncate border-b border-border bg-surface-2',
                'px-3 py-[9px] text-[10.5px] font-semibold tracking-[0.09em] text-faint uppercase',
                'shadow-[inset_0_-1px_0_var(--border)]',
                column.align === 'right' ? 'text-right' : 'text-left',
                column.priority ? PRIORITY_CLASS[column.priority] : null,
              )}
            >
              {column.header}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {rows.map((row) => (
          <tr
            key={config.rowKey(row)}
            onClick={() => onRowClick(row)}
            className="cursor-pointer hover:bg-surface-hover"
          >
            {config.columns.map((column) => (
              <Cell key={column.key} column={column} row={row} />
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}

function Cell<T>({ column, row }: { column: ColumnDef<T>; row: T }) {
  return (
    <td
      title={column.text?.(row)}
      className={cn(
        'truncate border-b border-border px-3 py-[8px] align-middle',
        column.align === 'right' ? 'text-right font-mono tabular-nums' : null,
        column.priority ? PRIORITY_CLASS[column.priority] : null,
      )}
    >
      {column.render(row)}
    </td>
  );
}

/** Placeholder rows with the same geometry, so the layout does not shift when data lands. */
export function DataTableSkeleton<T>({ config }: { config: ReportTableConfig<T> }) {
  return (
    <table className="w-full table-fixed border-separate border-spacing-0">
      <thead>
        <tr>
          {config.columns.map((column) => (
            <th
              key={column.key}
              scope="col"
              style={{ width: `${column.width}%` }}
              className={cn(
                'sticky top-[var(--appbar-h)] z-20 truncate border-b border-border bg-surface-2 px-3 py-[9px]',
                'text-[10.5px] font-semibold tracking-[0.09em] text-faint uppercase',
                column.align === 'right' ? 'text-right' : 'text-left',
                column.priority ? PRIORITY_CLASS[column.priority] : null,
              )}
            >
              {column.header}
            </th>
          ))}
        </tr>
      </thead>
      <tbody>
        {Array.from({ length: 12 }, (_, index) => (
          <tr key={index}>
            {config.columns.map((column) => (
              <td
                key={column.key}
                className={cn(
                  'border-b border-border px-3 py-[8px]',
                  column.priority ? PRIORITY_CLASS[column.priority] : null,
                )}
              >
                <span className="block h-[11px] animate-pulse rounded-[3px] bg-track" />
              </td>
            ))}
          </tr>
        ))}
      </tbody>
    </table>
  );
}
