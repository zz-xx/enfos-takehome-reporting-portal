import { Panel, PanelHeader } from '../../components/ui/Panel';
import { MiniBars, MiniBarsSkeleton, type MiniBarItem } from '../../components/ui/MiniBars';
import { MiniColumns, MiniColumnsSkeleton, type MiniColumnItem } from '../../components/ui/MiniColumns';
import { useReportRows, useReportSnapshot } from '../../hooks/useReports';
import { formatNumber } from '../../lib/format';
import type { DepartmentRow, ProjectRow } from '../../lib/types';

const TOP_N = 5;

/** One request returns all 120 projects; the API caps `size` at 200. */
const PROJECT_SNAPSHOT_SIZE = 200;

/**
 * The insight band between the summary strip and the report list.
 *
 * <h3>What these are allowed to show</h3>
 * Every panel here must show something the report cards below <em>cannot</em>. Charting a report's
 * status breakdown was the earlier mistake: those figures are already on its card, so the chart
 * restated what the reader could already see and simply pushed the list down the page.
 *
 * These three all read row-level data, which no card carries:
 *
 * | Panel | Shows | Why a card cannot |
 * |---|---|---|
 * | Top departments | relative size of the largest teams | cards give one org-wide total |
 * | People by location | geographic concentration | location is a row field, never aggregated |
 * | Project starts | delivery volume over time | no card has a time dimension |
 *
 * <h3>Cost</h3>
 * Two panels share the Departments fetch the table already uses. Only the timeline needs its own
 * request, and it takes the whole report in one page rather than the paginated first 50 — half a
 * report is a biased sample, not a distribution.
 *
 * Each panel is independently additive: any of them renders nothing if its data is unavailable, so
 * the report list is never blocked.
 */
export function InsightPanels() {
  return (
    <div className="mt-5 grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      <TopDepartmentsPanel />
      <PeopleByLocationPanel />
      <ProjectTimelinePanel />
    </div>
  );
}

/**
 * The largest departments by headcount.
 *
 * Shares a query key with the Departments report, so opening that report after viewing the
 * dashboard is served from cache.
 */
function TopDepartmentsPanel() {
  const { rows, isPending, isError } = useReportRows<DepartmentRow>('departments', '');

  if (isError) return null;
  if (isPending) {
    return (
      <Panel>
        <PanelHeader title="Top departments" count="by headcount" />
        <MiniBarsSkeleton rows={TOP_N} />
      </Panel>
    );
  }
  if (rows.length === 0) return null;

  const ranked = [...rows].sort((a, b) => b.employeeCount - a.employeeCount).slice(0, TOP_N);
  const items: MiniBarItem[] = ranked.map((row) => ({
    label: row.name,
    value: row.employeeCount,
    title: `${row.name} — ${formatNumber(row.employeeCount)} people in ${row.location}`,
  }));

  return (
    <Panel>
      <PanelHeader title="Top departments" count={`${items.length} of ${formatNumber(rows.length)}`} />
      <MiniBars items={items} max={items[0]?.value ?? 1} />
    </Panel>
  );
}

/**
 * Where the workforce actually sits.
 *
 * Several departments share an office, so this aggregates headcount by location — 18 departments
 * collapse to 13 places. That relationship exists only across rows, which is why no report card
 * can show it, and it reuses the fetch the panel above already made.
 */
function PeopleByLocationPanel() {
  const { rows, isPending, isError } = useReportRows<DepartmentRow>('departments', '');

  if (isError) return null;
  if (isPending) {
    return (
      <Panel>
        <PanelHeader title="People by location" count="headcount" />
        <MiniBarsSkeleton rows={TOP_N} />
      </Panel>
    );
  }
  if (rows.length === 0) return null;

  const byLocation = new Map<string, number>();
  for (const row of rows) {
    byLocation.set(row.location, (byLocation.get(row.location) ?? 0) + row.employeeCount);
  }

  const ranked = [...byLocation.entries()]
    .sort(([, a], [, b]) => b - a)
    .slice(0, TOP_N)
    .map(([location, people]) => ({
      label: location,
      value: people,
      title: `${location} — ${formatNumber(people)} people`,
    }));

  return (
    <Panel>
      <PanelHeader
        title="People by location"
        count={`${ranked.length} of ${formatNumber(byLocation.size)}`}
      />
      <MiniBars items={ranked} max={ranked[0]?.value ?? 1} />
    </Panel>
  );
}

/**
 * How many projects started each year.
 *
 * The one figure on this page with a time axis, so it is a column chart rather than a ranked bar
 * list — sorting years by size would destroy the very thing it shows. Planned work with a future
 * start date lands in the right-hand column, which is a real signal rather than an artefact.
 */
function ProjectTimelinePanel() {
  const { rows, isPending, isError } = useReportSnapshot<ProjectRow>(
    'projects',
    PROJECT_SNAPSHOT_SIZE,
  );

  if (isError) return null;
  if (isPending) {
    return (
      <Panel>
        <PanelHeader title="Project starts" count="by year" />
        <MiniColumnsSkeleton />
      </Panel>
    );
  }
  if (rows.length === 0) return null;

  const byYear = new Map<string, number>();
  for (const row of rows) {
    const year = row.startDate.slice(0, 4);
    byYear.set(year, (byYear.get(year) ?? 0) + 1);
  }

  const items: MiniColumnItem[] = [...byYear.entries()]
    .sort(([a], [b]) => a.localeCompare(b))
    .map(([year, started]) => ({
      label: year,
      value: started,
      title: `${started} project${started === 1 ? '' : 's'} started in ${year}`,
    }));

  return (
    <Panel>
      <PanelHeader title="Project starts" count={`${formatNumber(rows.length)} projects`} />
      <MiniColumns items={items} />
    </Panel>
  );
}
