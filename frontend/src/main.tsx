import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { App } from './App';
import { ApiError } from './lib/api';
import './index.css';

/**
 * One place for every data-fetching policy in the app.
 *
 * The retry rule is the interesting one. A 4xx will never succeed on retry — an unknown report id
 * stays unknown, an out-of-range page stays out of range — so retrying wastes time and delays the
 * error the user needs to see. Anything else (a network blip, a 5xx, a backend still starting up)
 * gets two more attempts with a short exponential backoff, which is the resilience behaviour the
 * design document calls for.
 */
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: (failureCount, error) => {
        if (error instanceof ApiError && error.status >= 400 && error.status < 500) {
          return false;
        }
        return failureCount < 2;
      },
      retryDelay: (attempt) => Math.min(400 * 2 ** attempt, 4_000),
      refetchOnWindowFocus: false,
      staleTime: 30_000,
    },
  },
});

const container = document.getElementById('root');
if (!container) {
  throw new Error('Root element #root is missing from index.html');
}

createRoot(container).render(
  <StrictMode>
    <QueryClientProvider client={queryClient}>
      <App />
    </QueryClientProvider>
  </StrictMode>,
);
