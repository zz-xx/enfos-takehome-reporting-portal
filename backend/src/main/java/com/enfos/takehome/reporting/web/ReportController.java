package com.enfos.takehome.reporting.web;

import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.service.ReportService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.concurrent.TimeUnit;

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
@Tag(name = "Reports", description = "Browse the available reports and read their rows")
public class ReportController {

    private static final Logger log = LoggerFactory.getLogger(ReportController.class);

    /** Page size used when the caller does not specify one. */
    private static final String DEFAULT_PAGE_SIZE = "50";

    /** Largest page a caller may request. An unbounded page size is a cheap denial-of-service. */
    private static final long MAX_PAGE_SIZE = 200;

    private final ReportService reportService;
    private final MeterRegistry meterRegistry;

    public ReportController(ReportService reportService, MeterRegistry meterRegistry) {
        this.reportService = reportService;
        this.meterRegistry = meterRegistry;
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
    @Operation(
            summary = "List available reports",
            description = "Metadata for every report the portal can open, including its current "
                    + "row count and when its data was last refreshed. Backs the landing page.")
    @ApiResponse(responseCode = "200", description = "The available reports")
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
    @Operation(
            summary = "Read a page of a report",
            description = "Returns one page of rows. When `q` is supplied it is matched, "
                    + "case-insensitively, against that report's searchable fields **before** "
                    + "pagination is applied, so `meta.total` is the size of the filtered result "
                    + "set. The row shape depends on the report: see `UserRow`, `DepartmentRow` "
                    + "and `ProjectRow`.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "A page of rows, plus pagination metadata"),
            @ApiResponse(responseCode = "400", description = "page or size outside its allowed range",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class))),
            @ApiResponse(responseCode = "404", description = "No report exists with that id",
                    content = @Content(schema = @Schema(implementation = ProblemDetail.class)))
    })
    public ReportEnvelope<?> getReport(
            @PathVariable
            @Parameter(description = "Which report to read",
                    schema = @Schema(allowableValues = {"users", "departments", "projects"}))
            String reportId,

            @RequestParam(required = false)
            @Parameter(description = "Case-insensitive substring filter, applied before pagination")
            String q,

            @RequestParam(defaultValue = "0")
            @Parameter(description = "Zero-based page index")
            @Min(0) int page,

            @RequestParam(defaultValue = DEFAULT_PAGE_SIZE)
            @Parameter(description = "Rows per page (1-200)")
            @Min(1) @Max(MAX_PAGE_SIZE) int size) {

        long startedAt = System.nanoTime();
        ReportEnvelope<?> envelope = reportService.fetchPage(reportId, q, page, size);
        long elapsedNanos = System.nanoTime() - startedAt;

        // Tagging by reportId is safe for metric cardinality: an unrecognised id throws in the
        // service above, so the tag can only ever take one of the registered report ids.
        Timer.builder("enfos.report.requests")
                .description("Report pages served")
                .tag("report", reportId)
                .register(meterRegistry)
                .record(elapsedNanos, TimeUnit.NANOSECONDS);

        log.info("Served report '{}' [page={} size={} q={}] -> {} of {} matching row(s) in {} ms",
                reportId, page, size, q == null ? "-" : q,
                envelope.data().size(), envelope.meta().total(),
                elapsedNanos / 1_000_000);

        return envelope;
    }
}
