import type { ButtonHTMLAttributes } from 'react';
import { cn } from '../../lib/tone';

type ButtonProps = ButtonHTMLAttributes<HTMLButtonElement> & {
  variant?: 'default' | 'quiet';
};

/** A control that says what it does. Labels are verbs, not nouns. */
export function Button({ variant = 'default', className, ...props }: ButtonProps) {
  return (
    <button
      type="button"
      className={cn(
        'cursor-pointer rounded-[5px] px-[13px] py-[6px] text-[13px] font-medium',
        'disabled:cursor-not-allowed disabled:opacity-50',
        variant === 'default'
          ? 'border border-border-strong bg-surface text-ink hover:bg-surface-hover'
          : 'border-0 bg-transparent text-accent hover:underline',
        className,
      )}
      {...props}
    />
  );
}
