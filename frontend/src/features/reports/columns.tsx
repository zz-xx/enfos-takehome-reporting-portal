import { Avatar } from '../../components/ui/Avatar';
import { Badge } from '../../components/ui/Badge';
import { EMPTY, formatDate, formatNumber, humanizeEnum } from '../../lib/format';
import { toneForProjectStatus, toneForUserStatus } from '../../lib/tone';
import type { DepartmentRow, ProjectRow, ReportRow, UserRow } from '../../lib/types';

/**
 * How one column of a report is presented.
 *
 * A single array of these drives three different renderers — the desktop table, the mobile card
 * list, and the row detail panel. That is the frontend counterpart of the backend's
 * `ReportDefinition`: adding a report is one column config here and one `@Component` there, and
 * nothing else changes on either side.
 *
 * @template T the row type this column reads
 */
export interface ColumnDef<T> {
  /** Unique within the report; also the React key. */
  key: string;
  header: string;
  /** Percentage of table width. The columns of a report must sum to 100. */
  width: number;
  align?: 'right';
  /**
   * When the column may be dropped as the viewport narrows. Omitted means never — those columns
   * survive to the narrowest table width, below which the whole table becomes cards and every
   * field returns.
   */
  priority?: 2 | 3;
  /** The column that titles a card and the detail panel. Exactly one per report. */
  primary?: boolean;
  render: (row: T) => React.ReactNode;
  /** Plain text for the `title` tooltip, so truncated values remain readable on hover. */
  text?: (row: T) => string;
}

export interface ReportTableConfig<T> {
  columns: ColumnDef<T>[];
  rowKey: (row: T) => string;
}

/**
 * When each priority disappears, as complete class names.
 *
 * Tailwind generates only the classes it can find as literal text in the source, so these must be
 * written out rather than assembled from a breakpoint variable.
 *
 * A caveat worth knowing, since it costs an afternoon to rediscover: that scan is plain text
 * extraction and it **does not skip comments**. Writing an example class name in a docblock is
 * enough to emit a rule for it, so this comment deliberately describes the breakpoints in prose.
 *
 * The thresholds follow Tailwind's own scale rather than bespoke pixel values — idiomatic, and a
 * better spread for tables of eight or nine columns than tighter custom stops would give:
 *
 * | Viewport         | Columns shown               |
 * |------------------|-----------------------------|
 * | 1280px and up    | everything                  |
 * | 1024px – 1280px  | priority 3 dropped          |
 * | 768px – 1024px   | priority 2 also dropped     |
 * | below 768px      | cards — every field returns |
 */
export const PRIORITY_CLASS: Record<2 | 3, string> = {
  2: 'max-lg:hidden',
  3: 'max-xl:hidden',
};

// --------------------------------------------------------------------------- shared renderers

const mono = (value: string) => <span className="font-mono text-[12px] text-muted">{value}</span>;
const dim = (value: string) => <span className="text-muted">{value}</span>;
const strong = (value: string) => <span className="font-semibold">{value}</span>;
const count = (value: number) => <>{formatNumber(value)}</>;

const date = (iso: string | null) =>
  iso ? <span className="text-muted">{formatDate(iso)}</span> : <span className="text-muted">{EMPTY}</span>;

const person = (name: string) => (
  <span className="flex min-w-0 items-center gap-[9px]">
    <Avatar name={name} />
    <span className="truncate font-semibold">{name}</span>
  </span>
);

// --------------------------------------------------------------------------- per-report configs

const usersConfig: ReportTableConfig<UserRow> = {
  rowKey: (row) => row.userId,
  columns: [
    { key: 'name', header: 'Name', width: 19, primary: true, render: (r) => person(r.name), text: (r) => r.name },
    { key: 'userId', header: 'User ID', width: 9, render: (r) => mono(r.userId), text: (r) => r.userId },
    { key: 'email', header: 'Email', width: 15, priority: 3, render: (r) => dim(r.email), text: (r) => r.email },
    { key: 'role', header: 'Role', width: 15, priority: 2, render: (r) => r.role, text: (r) => r.role },
    { key: 'department', header: 'Department', width: 13, render: (r) => dim(r.department), text: (r) => r.department },
    {
      key: 'status',
      header: 'Status',
      width: 10,
      render: (r) => <Badge tone={toneForUserStatus(r.status)}>{humanizeEnum(r.status)}</Badge>,
      text: (r) => humanizeEnum(r.status),
    },
    { key: 'createdDate', header: 'Created', width: 10, priority: 3, render: (r) => date(r.createdDate), text: (r) => formatDate(r.createdDate) },
    // 9%, not 7%: the uppercase, letter-spaced "Projects" header needs about 68px of content box,
    // and 7% of the content width left it truncated to "Projec…" as the last column.
    { key: 'projectCount', header: 'Projects', width: 9, priority: 2, align: 'right', render: (r) => count(r.projectCount) },
  ],
};

const departmentsConfig: ReportTableConfig<DepartmentRow> = {
  rowKey: (row) => row.departmentId,
  columns: [
    { key: 'name', header: 'Department', width: 24, primary: true, render: (r) => strong(r.name), text: (r) => r.name },
    { key: 'departmentId', header: 'ID', width: 11, render: (r) => mono(r.departmentId), text: (r) => r.departmentId },
    { key: 'manager', header: 'Manager', width: 21, priority: 2, render: (r) => person(r.manager), text: (r) => r.manager },
    { key: 'employeeCount', header: 'Employees', width: 13, align: 'right', render: (r) => count(r.employeeCount) },
    { key: 'location', header: 'Location', width: 19, render: (r) => dim(r.location), text: (r) => r.location },
    { key: 'projectCount', header: 'Projects', width: 12, priority: 3, align: 'right', render: (r) => count(r.projectCount) },
  ],
};

const projectsConfig: ReportTableConfig<ProjectRow> = {
  rowKey: (row) => row.projectId,
  columns: [
    { key: 'name', header: 'Project', width: 20, primary: true, render: (r) => strong(r.name), text: (r) => r.name },
    { key: 'projectId', header: 'ID', width: 9, render: (r) => mono(r.projectId), text: (r) => r.projectId },
    { key: 'department', header: 'Department', width: 14, render: (r) => dim(r.department), text: (r) => r.department },
    { key: 'owner', header: 'Owner', width: 14, priority: 2, render: (r) => person(r.owner), text: (r) => r.owner },
    {
      key: 'status',
      header: 'Status',
      width: 10,
      render: (r) => <Badge tone={toneForProjectStatus(r.status)}>{humanizeEnum(r.status)}</Badge>,
      text: (r) => humanizeEnum(r.status),
    },
    { key: 'startDate', header: 'Start', width: 9, priority: 3, render: (r) => date(r.startDate), text: (r) => formatDate(r.startDate) },
    { key: 'endDate', header: 'End', width: 9, priority: 3, render: (r) => date(r.endDate), text: (r) => formatDate(r.endDate) },
    { key: 'teamSize', header: 'Team', width: 6, priority: 2, align: 'right', render: (r) => count(r.teamSize) },
    { key: 'departmentsInvolved', header: 'Spans', width: 9, priority: 3, align: 'right', render: (r) => count(r.departmentsInvolved) },
  ],
};

/**
 * Resolves a report id to its table configuration.
 *
 * The cast is the one place the union is collapsed. It is unavoidable and honest: the report is
 * chosen by a URL segment, so its row type genuinely is not known until runtime. Every column
 * inside each config above is fully typed against its own row, which is where the safety matters.
 */
export function tableConfigFor(reportId: string): ReportTableConfig<ReportRow> | null {
  switch (reportId) {
    case 'users':
      return usersConfig as ReportTableConfig<ReportRow>;
    case 'departments':
      return departmentsConfig as ReportTableConfig<ReportRow>;
    case 'projects':
      return projectsConfig as ReportTableConfig<ReportRow>;
    default:
      return null;
  }
}
