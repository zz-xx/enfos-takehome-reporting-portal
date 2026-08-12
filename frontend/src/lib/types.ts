/**
 * The API contract, mirrored from the backend DTOs.
 *
 * Kept as hand-written types rather than generated from the OpenAPI document: the surface is four
 * endpoints and six records, so generation would add a build step and a dependency to save very
 * little. The trade-off is that these must be updated alongside the Java records — the compiler
 * catches the mistake the moment a component reads a field that no longer exists.
 */

/** Semantic weight of a landing-page figure. The backend never sends a colour. */
export type StatTone = 'GOOD' | 'WARNING' | 'INFO' | 'NEUTRAL';

/** One headline figure on a report card. `value` is a string so it can carry `"Engineering · 143"`. */
export interface ReportStat {
  label: string;
  value: string;
  tone: StatTone;
}

/** Landing-page metadata for one report. */
export interface ReportSummary {
  id: string;
  name: string;
  description: string;
  rowCount: number;
  /** ISO-8601 instant. Generation time here; the last ETL run in a real system. */
  lastUpdated: string;
  stats: ReportStat[];
}

/**
 * Pagination metadata. `hasNext` is supplied by the server rather than derived on the client,
 * which is what keeps the infinite-scroll page cursor free of off-by-one arithmetic.
 *
 * When a filter is applied, `total` is the size of the *filtered* result set.
 */
export interface PageMeta {
  total: number;
  page: number;
  size: number;
  totalPages: number;
  hasNext: boolean;
}

/** Every list endpoint returns this shape, including `/api/reports`. */
export interface ReportEnvelope<T> {
  data: T[];
  meta: PageMeta;
}

export type UserStatus = 'ACTIVE' | 'INACTIVE' | 'ON_LEAVE' | 'PENDING';
export type ProjectStatus = 'PLANNING' | 'ACTIVE' | 'ON_HOLD' | 'COMPLETED' | 'CANCELLED';

export interface UserRow {
  userId: string;
  name: string;
  email: string;
  role: string;
  department: string;
  status: UserStatus;
  /** ISO-8601 date, e.g. `2026-07-13`. */
  createdDate: string;
  projectCount: number;
}

export interface DepartmentRow {
  departmentId: string;
  name: string;
  manager: string;
  employeeCount: number;
  location: string;
  projectCount: number;
}

export interface ProjectRow {
  projectId: string;
  name: string;
  department: string;
  owner: string;
  status: ProjectStatus;
  startDate: string;
  /** Null while the project is still open. */
  endDate: string | null;
  teamSize: number;
  departmentsInvolved: number;
}

/** Any row a report can return. */
export type ReportRow = UserRow | DepartmentRow | ProjectRow;

/**
 * RFC 7807 error body, as produced by the backend's `@RestControllerAdvice`.
 *
 * `availableReports` is a non-standard extension the backend adds to its 404s, so an unknown
 * report id can be turned into a useful message rather than a dead end.
 */
export interface ProblemDetail {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  instance?: string;
  availableReports?: string[];
}
