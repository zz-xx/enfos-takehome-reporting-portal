package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.dto.ReportStat;

import java.util.List;

/**
 * Describes one report to the generic reporting machinery. <strong>This is the extension point of
 * the whole backend.</strong>
 *
 * <p>Adding a fourth report means writing one class that implements this interface and annotating
 * it {@code @Component}. Nothing else changes: no controller edit, no service edit, no registry
 * edit, no new endpoint. Component scanning finds the bean, Spring injects it into
 * {@link com.enfos.takehome.reporting.service.ReportService}'s constructor along with all the
 * others, and it immediately appears on the landing page and at
 * {@code GET /api/reports/{its-id}}.
 *
 * <h2>Why an interface rather than an abstract base class</h2>
 * The behaviour shared between reports — filtering, pagination, envelope construction — is
 * identical for all of them. Putting it in an abstract superclass would give each report its own
 * inherited <em>copy</em> of that logic: the source would be deduplicated but the structure would
 * not. Centralising it in a single service that operates on these descriptions means the pagination
 * code exists exactly once, and reports only describe what makes them different.
 *
 * @param <T> the domain type this report reads, e.g. {@code User}
 * @param <R> the display row type this report emits, e.g. {@code UserRow}
 */
public interface ReportDefinition<T, R> {

    /**
     * Stable machine identifier, used as the URL path segment.
     *
     * @return a lowercase, URL-safe id such as {@code "users"}
     */
    String id();

    /**
     * @return the human-readable title shown on the landing-page card
     */
    String name();

    /**
     * @return a one-line description shown beneath the title
     */
    String description();

    /**
     * Headline figures for this report's landing-page card.
     *
     * <p>Optional by design — a new report is useful the moment it can list its rows, and should
     * not be forced to invent statistics to compile. Reports that have something worth saying
     * override this; the rest inherit an empty list.
     *
     * <p>Each report chooses its own figures, which is what lets the registry stay uniform across
     * reports with completely different shapes: Users describes itself by employment status,
     * Departments by locations and headcount.
     *
     * @return zero or more figures, in display order
     */
    default List<ReportStat> stats() {
        return List.of();
    }

    /**
     * All rows of this report, unfiltered and unpaginated.
     *
     * <p>Returning the full list is correct <em>because</em> the data is already in memory —
     * filtering and slicing a Java list costs nothing. Backed by a real database this signature
     * would have to change to push the {@code WHERE} and {@code LIMIT} into SQL; see the design
     * document's analysis of that trade-off.
     *
     * @return every row, in stable display order
     */
    List<T> rows();

    /**
     * The text that a {@code ?q=} search matches against for a given row.
     *
     * <p>Each report decides which of its fields are searchable. Concatenating them here lets the
     * service implement case-insensitive substring search once, for every report.
     *
     * @param row the row to describe
     * @return the searchable text for that row
     */
    String searchableText(T row);

    /**
     * Converts a normalised domain object into its flat, display-ready row.
     *
     * <p>This is where foreign keys become names and derived columns are computed. It is applied
     * only to the rows of the page actually being returned, so per-row derivation cost scales with
     * page size rather than with the size of the report.
     *
     * @param domainObject the row to convert
     * @return the display representation
     */
    R toRow(T domainObject);
}
