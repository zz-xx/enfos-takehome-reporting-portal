package com.enfos.takehome.reporting.web;

import com.enfos.takehome.reporting.exception.ReportNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Translates exceptions into RFC 7807 {@code application/problem+json} responses.
 *
 * <p>Centralising this means no controller contains a {@code try/catch}, and every error response
 * has the same shape regardless of where it originated.
 *
 * <p>Extends {@link ResponseEntityExceptionHandler} rather than starting from scratch so that
 * Spring MVC's own exceptions — unreadable bodies, unsupported methods, unknown paths, type
 * mismatches such as {@code ?page=abc} — keep their correct status codes instead of being swallowed
 * by the catch-all below.
 */
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * An unknown report id is a client mistake, so it returns 404 — and says which ids would have
     * worked. Listing them is safe because the same list is public at {@code GET /api/reports}, and
     * it turns a dead end into a self-correcting error.
     *
     * @param ex the thrown exception, carrying the bad id and the valid ones
     * @return a 404 problem detail
     */
    @ExceptionHandler(ReportNotFoundException.class)
    public ProblemDetail handleReportNotFound(ReportNotFoundException ex) {
        log.warn("Unknown report requested: '{}' (available: {})",
                ex.getReportId(), ex.getAvailableReports());

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Report not found");
        problem.setProperty("requestedReport", ex.getReportId());
        problem.setProperty("availableReports", ex.getAvailableReports());
        return problem;
    }

    /**
     * Overridden purely to replace the framework's generic wording with a message that states the
     * actual bounds, so a caller can fix the request without reading the API docs.
     */
    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException ex,
            HttpHeaders headers,
            HttpStatusCode status,
            WebRequest request) {

        log.warn("Rejected request with invalid parameters: {}", ex.getMessage());

        ProblemDetail problem = ProblemDetail.forStatus(HttpStatus.BAD_REQUEST);
        problem.setTitle("Invalid request parameters");
        problem.setDetail("'page' must be 0 or greater and 'size' must be between 1 and 200.");
        return handleExceptionInternal(ex, problem, headers, HttpStatus.BAD_REQUEST, request);
    }

    /**
     * Last resort for genuinely unexpected failures.
     *
     * <p>The stack trace is logged in full and deliberately <em>not</em> returned: internal details
     * in an error body are an information-disclosure risk and are useless to the caller regardless.
     *
     * @param ex the unhandled exception
     * @return a 500 problem detail with a generic message
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled exception while serving request", ex);

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "An unexpected error occurred while processing the request.");
        problem.setTitle("Internal server error");
        return problem;
    }
}
