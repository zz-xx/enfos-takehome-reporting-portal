import type { StatTone } from '../../lib/types';
import { cn, TONE_BADGE } from '../../lib/tone';

interface BadgeProps {
  tone: StatTone;
  children: React.ReactNode;
  className?: string;
}

/** A small status pill. State is carried by shape and colour together, never colour alone. */
export function Badge({ tone, children, className }: BadgeProps) {
  return (
    <span
      className={cn(
        'inline-flex max-w-full items-center overflow-hidden rounded-[3px] px-[7px] py-[2px]',
        'text-[11.5px] font-medium text-ellipsis whitespace-nowrap',
        TONE_BADGE[tone],
        className,
      )}
    >
      {children}
    </span>
  );
}
