import { useEffect, useRef } from 'react';
import { Spinner } from '../../components/ui/Skeleton';
import { formatNumber } from '../../lib/format';

interface LoadMoreSentinelProps {
  hasMore: boolean;
  isLoadingMore: boolean;
  loadedCount: number;
  totalCount: number;
  onLoadMore: () => void;
}

/**
 * Loads the next page as it scrolls into view.
 *
 * An `IntersectionObserver` rather than a scroll listener: it cannot miss a fast scroll, and it
 * costs nothing when idle. The `rootMargin` starts the request a few hundred pixels early so the
 * next rows are usually there before the user reaches the bottom.
 *
 * The `isLoadingMore` guard matters — without it the observer fires again on every intersection
 * change while a request is in flight and requests the same page repeatedly.
 *
 * Also acts as the status line, so there is one element saying what is happening rather than a
 * separate spinner and footer. It is an `aria-live` region so the arrival of new rows is announced
 * rather than silently changing the page under a screen reader.
 */
export function LoadMoreSentinel({
  hasMore,
  isLoadingMore,
  loadedCount,
  totalCount,
  onLoadMore,
}: LoadMoreSentinelProps) {
  const ref = useRef<HTMLDivElement>(null);

  useEffect(() => {
    const element = ref.current;
    if (!element || !hasMore) {
      return;
    }

    const observer = new IntersectionObserver(
      (entries) => {
        if (entries[0]?.isIntersecting && !isLoadingMore) {
          onLoadMore();
        }
      },
      { rootMargin: '320px' },
    );

    observer.observe(element);
    return () => observer.disconnect();
  }, [hasMore, isLoadingMore, onLoadMore]);

  return (
    <div
      ref={ref}
      aria-live="polite"
      className="border-t border-border bg-surface-2 px-4 py-[15px] text-center
                 font-mono text-[11.5px] text-faint"
    >
      {hasMore ? (
        <>
          <Spinner className="mr-[7px]" />
          Loading more…
        </>
      ) : (
        `All ${formatNumber(totalCount)} row${totalCount === 1 ? '' : 's'} loaded`
      )}
      {hasMore ? <span className="sr-only"> {formatNumber(loadedCount)} loaded so far</span> : null}
    </div>
  );
}
