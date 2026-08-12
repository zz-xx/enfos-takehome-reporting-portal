import { useEffect, useState } from 'react';

/**
 * Delays a rapidly changing value until it settles.
 *
 * Used for the table's row filter: typing "engineering" would otherwise issue eleven requests, ten
 * of which are already stale by the time they return. The input itself stays uncontrolled-feeling
 * and instant — only the value the query reads is delayed.
 *
 * @param value the live value
 * @param delayMs how long it must be unchanged before it is published
 */
export function useDebouncedValue<T>(value: T, delayMs = 300): T {
  const [settled, setSettled] = useState(value);

  useEffect(() => {
    const timer = setTimeout(() => setSettled(value), delayMs);
    return () => clearTimeout(timer);
  }, [value, delayMs]);

  return settled;
}
