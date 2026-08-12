/**
 * Display formatting.
 *
 * Kept out of the components so that every date and number in the app is rendered the same way,
 * and so the choices are reviewable in one place rather than scattered across render functions.
 */

const DATE_FORMAT = new Intl.DateTimeFormat('en-GB', {
  day: 'numeric',
  month: 'short',
  year: 'numeric',
});

const NUMBER_FORMAT = new Intl.NumberFormat('en-GB');

/** Em-dash. Used wherever a value is legitimately absent, never the string "null". */
export const EMPTY = '—';

/**
 * Formats an ISO date as `13 Jul 2026`.
 *
 * @param iso an ISO-8601 date, or null for an open-ended value
 */
export function formatDate(iso: string | null | undefined): string {
  if (!iso) {
    return EMPTY;
  }
  const parsed = new Date(iso);
  return Number.isNaN(parsed.getTime()) ? EMPTY : DATE_FORMAT.format(parsed);
}

/** Thousands-separated integer. */
export function formatNumber(value: number): string {
  return NUMBER_FORMAT.format(value);
}

const RELATIVE_FORMAT = new Intl.RelativeTimeFormat('en-GB', { numeric: 'auto' });

const RELATIVE_STEPS: Array<[Intl.RelativeTimeFormatUnit, number]> = [
  ['second', 60],
  ['minute', 60],
  ['hour', 24],
  ['day', 7],
  ['week', 4.35],
  ['month', 12],
  ['year', Number.POSITIVE_INFINITY],
];

/**
 * Formats an instant as `3 minutes ago`.
 *
 * Used for each report's `lastUpdated`. A relative time answers the question a reader actually has
 * — is this fresh? — which an absolute timestamp does not; the exact value goes in a tooltip.
 *
 * @param iso an ISO-8601 instant
 */
export function formatRelative(iso: string): string {
  const then = new Date(iso).getTime();
  if (Number.isNaN(then)) {
    return EMPTY;
  }

  let delta = (then - Date.now()) / 1000;
  for (const [unit, span] of RELATIVE_STEPS) {
    if (Math.abs(delta) < span) {
      return RELATIVE_FORMAT.format(Math.round(delta), unit);
    }
    delta /= span;
  }
  return RELATIVE_FORMAT.format(Math.round(delta), 'year');
}

/** Turns `ON_LEAVE` into `On leave` for display. */
export function humanizeEnum(value: string): string {
  const words = value.replace(/_/g, ' ').toLowerCase();
  return words.charAt(0).toUpperCase() + words.slice(1);
}

/** Up to two initials, for avatar tiles. */
export function initialsOf(name: string): string {
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0]?.toUpperCase() ?? '')
    .join('');
}

/**
 * A stable hue, 0–359, derived from a name.
 *
 * Only the hue is computed here. Lightness and chroma live in CSS, keyed off `--avatar-hue`, so
 * avatars re-theme with everything else and no component has to know which theme is active — which
 * also avoids 750 rows each subscribing to a media query.
 *
 * The chroma chosen in CSS is deliberately low: saturation in this app means *status*, and an
 * avatar competing with a badge for attention would undermine that. This adds texture to the name
 * column without adding meaning.
 */
export function hueFor(name: string): number {
  let hash = 0;
  for (let i = 0; i < name.length; i += 1) {
    hash = (hash * 31 + name.charCodeAt(i)) % 360;
  }
  return hash;
}
