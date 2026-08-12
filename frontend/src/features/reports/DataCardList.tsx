import type { ReportTableConfig } from './columns';

interface DataCardListProps<T> {
  config: ReportTableConfig<T>;
  rows: T[];
  onRowClick: (row: T) => void;
}

/**
 * The narrow-viewport presenter.
 *
 * Reads the *same* column definitions as {@link DataTable}, so the two can never disagree about
 * what a report contains — it is a second presenter, not a second data path.
 *
 * A horizontally scrolling table is the answer that says nobody thought about small screens. Here
 * each row becomes a card: the primary column titles it and every other field appears as a
 * label/value pair. Note that **nothing is hidden** — the column priorities that drop fields on a
 * narrow table do not apply, because a card has vertical room the table did not.
 *
 * Rendered as a list rather than a restyled `<table>`, so assistive technology is not told this is
 * tabular when it no longer reads as a table.
 */
export function DataCardList<T>({ config, rows, onRowClick }: DataCardListProps<T>) {
  const primary = config.columns.find((column) => column.primary);
  const rest = config.columns.filter((column) => !column.primary);

  return (
    <ul className="flex list-none flex-col gap-[10px] p-3">
      {rows.map((row) => (
        <li key={config.rowKey(row)}>
          <button
            type="button"
            onClick={() => onRowClick(row)}
            className="w-full cursor-pointer rounded-[5px] border border-border bg-surface
                       px-[13px] py-[11px] text-left hover:bg-surface-hover"
          >
            {primary ? (
              <div className="mb-[7px] border-b border-border pb-2">{primary.render(row)}</div>
            ) : null}

            <dl className="flex flex-col gap-[3px]">
              {rest.map((column) => (
                <div key={column.key} className="flex items-baseline justify-between gap-[14px]">
                  <dt
                    className="flex-none text-[10.5px] font-semibold tracking-[0.09em]
                               text-faint uppercase"
                  >
                    {column.header}
                  </dt>
                  <dd className="min-w-0 truncate text-right">{column.render(row)}</dd>
                </div>
              ))}
            </dl>
          </button>
        </li>
      ))}
    </ul>
  );
}
