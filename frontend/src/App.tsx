import { BrowserRouter, Link, Route, Routes } from 'react-router-dom';
import { AppShell } from './components/layout/AppShell';
import { Panel } from './components/ui/Panel';
import { EmptyState } from './components/ui/States';
import { ReportsLandingPage } from './routes/ReportsLandingPage';
import { ReportDetailPage } from './routes/ReportDetailPage';

/**
 * Routes are real URLs, not view state.
 *
 * That is what makes the browser back button work, lets a report be linked to or refreshed without
 * losing your place, and means getting back to the landing page does not depend on a single bespoke
 * control.
 */
export function App() {
  return (
    <BrowserRouter>
      <AppShell>
        <Routes>
          <Route path="/" element={<ReportsLandingPage />} />
          <Route path="/reports/:reportId" element={<ReportDetailPage />} />
          <Route path="*" element={<NotFoundPage />} />
        </Routes>
      </AppShell>
    </BrowserRouter>
  );
}

function NotFoundPage() {
  return (
    <div className="py-[26px]">
      <Panel>
        <EmptyState
          title="Page not found"
          detail="That address does not match anything in the portal."
          action={
            <Link
              to="/"
              className="text-[13px] font-medium text-accent hover:underline"
            >
              Back to reporting
            </Link>
          }
        />
      </Panel>
    </div>
  );
}
