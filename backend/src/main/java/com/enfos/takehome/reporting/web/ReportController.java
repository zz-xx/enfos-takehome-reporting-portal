package com.enfos.takehome.reporting.web;

import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.service.ReportService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * The reporting API.
 *
 * <p>Kept deliberately thin: it translates HTTP into a service call and back, and does nothing else. No
 * filtering, no pagination arithmetic, or data access is done here. This keeps the core logic testable
 * without a servlet container and keeps this class readable at a glance.
 *
 * <h2>One handler, three required endpoints</h2>
 * {@code GET /api/reports/{reportId}} serves {@code /api/reports/users},
 * {@code /api/reports/departments} and {@code /api/reports/projects} exactly as the specification
 * requires, while remaining a single method. It is also the more REST-correct shape:
 * {@code /api/reports} is a collection and each report is a member of it. The cost is that an
 * unknown id must produce a clean 404 rather than an empty 200 — handled by
 * {@link GlobalExceptionHandler}.
 *
 * <h2>Parameter validation</h2>
 * The constraints below are enforced by Spring's built-in handler-method validation, which turns a
 * violation into a 400. Note the absence of {@code @Validated} on the class: adding it would route
 * validation through a proxy instead and produce a 500-shaped {@code ConstraintViolationException}.
 */
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private static final Logger log = LoggerFactory.getLogger(ReportController.class);

    /** Largest page a caller may request. Unbounded page sizes are a cheap denial-of-service. */
    private static final String MAX_PAGE_SIZE = "200";

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    /**
     * Lists the reports available to open, for the landing page.
     *
     * <p>Wrapped in the same envelope as the paginated endpoints even though there is nothing to
     * paginate, so that clients can parse every list response identically.
     *
     * @return metadata for each registered report
     */
    @GetMapping
    public ReportEnvelope<ReportSummary> listReports() {
        List<ReportSummary> summaries = reportService.listReports();
        log.info("Listed {} available report(s)", summaries.size());
        return ReportEnvelope.ofAll(summaries);
    }

    /**
     * Returns one page of a report's rows.
     *
     * @param reportId which report to read, e.g. {@code users}
     * @param q        optional case-insensitive substring filter, applied before pagination
     * @param page     zero-based page index
     * @param size     rows per page, 1–200
     * @return the page of rows plus metadata for the full filtered result set
     */
    @GetMapping("/{reportId}")
    public ReportEnvelope<?> getReport(
            @PathVariable String reportId,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {

        long startedAt = System.nanoTime();
        ReportEnvelope<?> envelope = reportService.fetchPage(reportId, q, page, size);

        log.info("Served report '{}' [page={} size={} q={}] -> {} of {} matching row(s) in {} ms",
                reportId, page, size, q == null ? "-" : q,
                envelope.data().size(), envelope.meta().total(),
                (System.nanoTime() - startedAt) / 1_000_000);

        return envelope;
    }
}
