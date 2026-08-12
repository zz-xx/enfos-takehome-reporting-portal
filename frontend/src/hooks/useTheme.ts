import { useCallback, useEffect, useState } from 'react';

export type Theme = 'light' | 'dark';

const STORAGE_KEY = 'enfos.theme';
const DARK_QUERY = '(prefers-color-scheme: dark)';

/** What the page is currently showing, whether that came from a choice or from the OS. */
function resolveTheme(): Theme {
  const explicit = document.documentElement.getAttribute('data-theme');
  if (explicit === 'light' || explicit === 'dark') {
    return explicit;
  }
  return window.matchMedia(DARK_QUERY).matches ? 'dark' : 'light';
}

function hasExplicitChoice(): boolean {
  try {
    const saved = localStorage.getItem(STORAGE_KEY);
    return saved === 'light' || saved === 'dark';
  } catch {
    return false;
  }
}

/**
 * Reads and toggles the colour theme.
 *
 * Three states rather than two: an explicit choice, and the default of following the OS. While the
 * user has made no choice, the OS is tracked live — so changing the system theme updates the app
 * without a reload. Making a choice stops that tracking, which is what a choice should mean.
 *
 * The initial value is applied by an inline script in `index.html`, before first paint; this hook
 * only mirrors and mutates it.
 */
export function useTheme(): { theme: Theme; toggle: () => void } {
  const [theme, setTheme] = useState<Theme>(resolveTheme);

  useEffect(() => {
    if (hasExplicitChoice()) {
      return;
    }
    const media = window.matchMedia(DARK_QUERY);
    const onChange = () => setTheme(media.matches ? 'dark' : 'light');
    media.addEventListener('change', onChange);
    return () => media.removeEventListener('change', onChange);
  }, [theme]);

  const toggle = useCallback(() => {
    const next: Theme = resolveTheme() === 'dark' ? 'light' : 'dark';
    document.documentElement.setAttribute('data-theme', next);
    try {
      localStorage.setItem(STORAGE_KEY, next);
    } catch {
      // Storage unavailable — the choice simply will not survive a reload.
    }
    setTheme(next);
  }, []);

  return { theme, toggle };
}
