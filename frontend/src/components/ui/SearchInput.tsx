import { cn } from '../../lib/tone';

interface SearchInputProps {
  value: string;
  onChange: (value: string) => void;
  placeholder: string;
  /** Accessible name. Required — the magnifier icon is decorative and names nothing. */
  label: string;
  className?: string;
}

/** A search field with a leading icon. */
export function SearchInput({ value, onChange, placeholder, label, className }: SearchInputProps) {
  return (
    <label className={cn('relative flex items-center', className)}>
      <span className="sr-only">{label}</span>
      <svg
        aria-hidden="true"
        width="13"
        height="13"
        viewBox="0 0 24 24"
        fill="none"
        stroke="currentColor"
        strokeWidth="2.2"
        strokeLinecap="round"
        className="pointer-events-none absolute left-2 text-faint"
      >
        <circle cx="11" cy="11" r="7" />
        <path d="m20 20-3.5-3.5" />
      </svg>
      <input
        type="search"
        value={value}
        placeholder={placeholder}
        onChange={(event) => onChange(event.target.value)}
        className={cn(
          'w-full rounded-[5px] border border-border bg-surface py-[5px] pr-[9px] pl-[27px]',
          'text-[13px] text-ink placeholder:text-faint',
        )}
      />
    </label>
  );
}
