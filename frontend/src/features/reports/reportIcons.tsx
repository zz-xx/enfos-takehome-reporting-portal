/**
 * A glyph per report, so the list is scannable by shape as well as by name.
 *
 * Presentation only, and deliberately client-side: which glyph represents a report is a design
 * decision, not data, and shipping icon names out of Java would be the wrong seam. A report with
 * no entry falls back to a generic mark rather than rendering nothing.
 */
const PATHS: Record<string, React.ReactNode> = {
  users: (
    <>
      <circle cx="9" cy="8" r="3.2" />
      <path d="M3.5 19a5.5 5.5 0 0 1 11 0" />
      <path d="M16 6.2a3 3 0 0 1 0 5.6" />
      <path d="M17.5 14.4A5 5 0 0 1 20.5 19" />
    </>
  ),
  departments: (
    <>
      <rect x="9" y="3" width="6" height="5" rx="1" />
      <rect x="2.5" y="15" width="6" height="5" rx="1" />
      <rect x="15.5" y="15" width="6" height="5" rx="1" />
      <path d="M12 8v3.5M5.5 15v-2a1.5 1.5 0 0 1 1.5-1.5h10a1.5 1.5 0 0 1 1.5 1.5v2" />
    </>
  ),
  projects: (
    <>
      <rect x="2.8" y="6.5" width="18.4" height="13.5" rx="1.6" />
      <path d="M8.6 6.5V5a1.6 1.6 0 0 1 1.6-1.6h3.6A1.6 1.6 0 0 1 15.4 5v1.5" />
      <path d="M2.8 12h18.4" />
    </>
  ),
};

const FALLBACK = (
  <>
    <rect x="4" y="3" width="16" height="18" rx="1.8" />
    <path d="M8 8h8M8 12h8M8 16h5" />
  </>
);

export function ReportIcon({ reportId }: { reportId: string }) {
  return (
    <svg
      width="16"
      height="16"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth="1.7"
      strokeLinecap="round"
      strokeLinejoin="round"
      aria-hidden="true"
    >
      {PATHS[reportId] ?? FALLBACK}
    </svg>
  );
}
