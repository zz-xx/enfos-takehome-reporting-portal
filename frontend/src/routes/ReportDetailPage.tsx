import { useParams } from 'react-router-dom';
import { Panel, PanelHeader } from '../components/ui/Panel';
import { EmptyState } from '../components/ui/States';
import { useReports } from '../hooks/useReports';

/**
 * Placeholder for the table view, built in the next stage.
 *
 * Present now so the landing page has somewhere real to navigate: the route, the breadcrumb and the
 * back behaviour are all verifiable before the table exists.
 */
export function ReportDetailPage() {
  const { reportId = '' } = useParams();
  const { data: reports } = useReports();
  const report = reports?.find((candidate) => candidate.id === reportId);

  return (
    <>
      <div className="py-[26px] pb-4">
        <h1 className="text-[21px] font-semibold tracking-[-0.014em] text-balance">
          {report?.name ?? reportId}
        </h1>
        <p className="mt-[3px] text-[13px] text-muted">{report?.description}</p>
      </div>

      <Panel>
        <PanelHeader title="Rows" />
        <EmptyState title="Table view arrives in the next stage" detail={`Report: ${reportId}`} />
      </Panel>
    </>
  );
}
