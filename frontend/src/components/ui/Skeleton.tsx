import { cn } from '../../lib/tone';

interface SkeletonProps {
  className?: string;
}

/**
 * A placeholder block shown while content loads.
 *
 * Preferred over a spinner for initial loads because it preserves the layout: nothing shifts when
 * the real content arrives, which reads as faster even when it is not.
 */
export function Skeleton({ className }: SkeletonProps) {
  return <span className={cn('block animate-pulse rounded-[3px] bg-track', className)} />;
}

/** An inline spinner, for "more is on the way" rather than "nothing is here yet". */
export function Spinner({ className }: SkeletonProps) {
  return (
    <span
      aria-hidden="true"
      className={cn(
        'inline-block size-[11px] animate-spin rounded-full align-[-1px]',
        'border-[1.6px] border-border-strong border-t-accent',
        className,
      )}
    />
  );
}
