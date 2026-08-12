import type { ProjectStatus, StatTone, UserStatus } from './types';

/**
 * The single place semantic tone becomes colour.
 *
 * The API never sends a colour — it sends `GOOD`, `WARNING`, `INFO` or `NEUTRAL`. Resolving that
 * here means a status badge in a table and a figure on a landing-page card are guaranteed to agree,
 * and re-theming the whole app is one edit rather than a search across components.
 *
 * Class names are written out in full because Tailwind scans source text for them; building them
 * by concatenation would produce classes that are never generated.
 */
export const TONE_BADGE: Record<StatTone, string> = {
  GOOD: 'bg-good-bg text-good',
  WARNING: 'bg-warn-bg text-warn',
  INFO: 'bg-info-bg text-info',
  NEUTRAL: 'bg-neutral-bg text-neutral',
};

export const TONE_DOT: Record<StatTone, string> = {
  GOOD: 'bg-good',
  WARNING: 'bg-warn',
  INFO: 'bg-info',
  NEUTRAL: 'bg-neutral',
};

/** Employment status → tone. */
export function toneForUserStatus(status: UserStatus): StatTone {
  switch (status) {
    case 'ACTIVE':
      return 'GOOD';
    case 'ON_LEAVE':
      return 'WARNING';
    case 'PENDING':
      return 'INFO';
    case 'INACTIVE':
      return 'NEUTRAL';
  }
}

/** Project lifecycle status → tone. */
export function toneForProjectStatus(status: ProjectStatus): StatTone {
  switch (status) {
    case 'ACTIVE':
      return 'GOOD';
    case 'ON_HOLD':
      return 'WARNING';
    case 'PLANNING':
      return 'INFO';
    case 'COMPLETED':
    case 'CANCELLED':
      return 'NEUTRAL';
  }
}

/** Joins class names, dropping falsy entries. Avoids a dependency for a five-line need. */
export function cn(...parts: Array<string | false | null | undefined>): string {
  return parts.filter(Boolean).join(' ');
}
