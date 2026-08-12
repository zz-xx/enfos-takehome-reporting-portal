import type { CSSProperties } from 'react';
import { hueFor, initialsOf } from '../../lib/format';
import { cn } from '../../lib/tone';

interface AvatarProps {
  name: string;
  className?: string;
}

/**
 * Initials tile, tinted from the name.
 *
 * Only the hue is set here; the CSS rule for `.avatar-tint` supplies lightness and chroma per
 * theme. That keeps the component theme-agnostic — important when there may be several hundred of
 * these on screen and each subscribing to a media query would be wasteful.
 */
export function Avatar({ name, className }: AvatarProps) {
  return (
    <span
      aria-hidden="true"
      style={{ '--avatar-hue': hueFor(name) } as CSSProperties}
      className={cn(
        'avatar-tint grid size-6 flex-none place-items-center rounded-full',
        'border border-border text-[10px] font-semibold',
        className,
      )}
    >
      {initialsOf(name)}
    </span>
  );
}
