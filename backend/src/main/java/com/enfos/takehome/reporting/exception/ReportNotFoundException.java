package com.enfos.takehome.reporting.exception;

import java.util.Collection;
import java.util.List;

/**
 * Thrown when a request names a report that is not in the registry.
 *
 * <p>Carries the set of report ids that <em>are</em> available, so the error response can tell the
 * caller how to fix the request rather than merely that it was wrong. That detail is safe to
 * expose here because the same list is already public at {@code GET /api/reports}.
 */
public class ReportNotFoundException extends RuntimeException {

    private final String reportId;
    private final List<String> availableReports;

    /**
     * @param reportId         the unrecognised report id from the request
     * @param availableReports the ids currently registered
     */
    public ReportNotFoundException(String reportId, Collection<String> availableReports) {
        super("No report registered with id '%s'".formatted(reportId));
        this.reportId = reportId;
        this.availableReports = List.copyOf(availableReports);
    }

    /**
     * @return the unrecognised report id
     */
    public String getReportId() {
        return reportId;
    }

    /**
     * @return the ids that would have worked
     */
    public List<String> getAvailableReports() {
        return availableReports;
    }
}
