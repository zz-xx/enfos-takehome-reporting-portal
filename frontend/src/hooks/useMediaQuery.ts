import { useEffect, useState } from 'react';

/**
 * Tracks a CSS media query from JavaScript.
 *
 * Used to choose between the table and the card presenter rather than rendering both and hiding one
 * with CSS. At 750 rows that difference is 750 extra DOM subtrees that are never seen, so this is a
 * real saving rather than a stylistic preference.
 *
 * @param query a media query string, e.g. `(max-width: 767px)`
 */
export function useMediaQuery(query: string): boolean {
  const [matches, setMatches] = useState(() => window.matchMedia(query).matches);

  useEffect(() => {
    const media = window.matchMedia(query);
    const onChange = () => setMatches(media.matches);
    onChange();
    media.addEventListener('change', onChange);
    return () => media.removeEventListener('change', onChange);
  }, [query]);

  return matches;
}
