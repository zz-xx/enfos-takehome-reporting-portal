package com.enfos.takehome.reporting.service;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.dto.PageMeta;
import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.exception.ReportNotFoundException;
import com.enfos.takehome.reporting.report.ReportDefinition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * The registry of available reports, and the single implementation of search and pagination.
 *
 * <h2>How the registry populates itself</h2>
 * The constructor asks for {@code List<ReportDefinition<?, ?>>}. Spring supplies <em>every</em>
 * bean implementing that interface, ordered by each bean's {@code @Order}. Nothing in the codebase
 * maintains a hand-written list of reports, so adding one cannot involve forgetting to register it.
 *
 * <h2>Why filtering and pagination live here rather than per report</h2>
 * They are identical for every report. Implementing them once, against the
 * {@link ReportDefinition} description, means a new report inherits working search and paging for
 * free — and a bug in the pagination arithmetic can only exist in one place.
 */
@Service
public class ReportService {

    private static final Logger log = LoggerFactory.getLogger(ReportService.class);

    private final Map<String, ReportDefinition<?, ?>> registry;
    private final Instant lastUpdated;

    /**
     * @param definitions every {@link ReportDefinition} bean, injected by Spring in {@code @Order}
     *                    sequence
     * @param seedData    the dataset, consulted only for its generation timestamp
     */
    public ReportService(List<ReportDefinition<?, ?>> definitions, SeedData seedData) {
        this.registry = Collections.unmodifiableMap(definitions.stream()
                .collect(Collectors.toMap(
                        ReportDefinition::id,
                        Function.identity(),
                        (first, duplicate) -> {
                            throw new IllegalStateException(
                                    "Two reports share the id '%s'".formatted(first.id()));
                        },
                        LinkedHashMap::new)));
        this.lastUpdated = seedData.generatedAt();
        log.info("Report registry initialised with {} report(s): {}", registry.size(), registry.keySet());
    }

    /**
     * Metadata for every available report — what the landing page renders.
     *
     * @return one summary per registered report, in display order
     */
    public List<ReportSummary> listReports() {
        return registry.values().stream()
                .map(definition -> new ReportSummary(
                        definition.id(),
                        definition.name(),
                        definition.description(),
                        definition.rows().size(),
                        lastUpdated,
                        definition.stats()))
                .toList();
    }

    /**
     * @return the ids of every registered report
     */
    public Set<String> reportIds() {
        return registry.keySet();
    }

    /**
     * Returns one page of a report, optionally filtered.
     *
     * @param reportId which report to read
     * @param query    case-insensitive substring to match, or {@code null}/blank for no filtering
     * @param page     zero-based page index
     * @param size     maximum rows to return
     * @return the page of display rows plus metadata describing the full (filtered) result set
     * @throws ReportNotFoundException if no report is registered under {@code reportId}
     */
    public ReportEnvelope<?> fetchPage(String reportId, String query, int page, int size) {
        ReportDefinition<?, ?> definition = registry.get(reportId);
        if (definition == null) {
            throw new ReportNotFoundException(reportId, registry.keySet());
        }
        return buildPage(definition, query, page, size);
    }

    /**
     * Filters, slices, and maps a page of rows.
     *
     * <p>Declaring type parameters here is what lets the body work with a concrete row type even
     * though the registry stores wildcards: passing a {@code ReportDefinition<?, ?>} to this method
     * triggers Java's capture conversion, binding {@code T} and {@code R} for the duration of the
     * call. That is what keeps the generic machinery type-safe without any casting.
     *
     * <p>Order of operations matters: <strong>filter first, then paginate</strong>. Paginating
     * before filtering would return fewer than {@code size} rows per page and make
     * {@code meta.total} meaningless.
     */
    private <T, R> ReportEnvelope<R> buildPage(ReportDefinition<T, R> definition,
                                               String query, int page, int size) {
        List<T> matching = filter(definition, query);
        int total = matching.size();

        // Widened to long deliberately: page is only bounded below, so page * size can overflow int
        // for a large page index. An out-of-range page is a valid empty slice, not an error.
        long offset = (long) page * size;
        int from = offset >= total ? total : (int) offset;
        int to = Math.min(from + size, total);

        List<R> rows = matching.subList(from, to).stream()
                .map(definition::toRow)
                .toList();

        log.debug("Report '{}': {} of {} rows after filter, returning [{}, {})",
                definition.id(), total, definition.rows().size(), from, to);

        return new ReportEnvelope<>(rows, PageMeta.of(total, page, size));
    }

    /**
     * Case-insensitive substring match against each row's searchable text.
     *
     * <p>The search must happen on the server. Filtering in the browser would only ever see rows
     * already fetched, so a query matching a row on an unloaded page would silently return
     * nothing — wrong in a way the user cannot detect.
     *
     * <p>This rebuilds and lowercases each row's searchable text per request. At a few hundred rows
     * that is well under a millisecond; a dataset large enough for it to matter would be large
     * enough to belong in a database, where the filter would become a SQL {@code WHERE} clause.
     */
    private <T, R> List<T> filter(ReportDefinition<T, R> definition, String query) {
        List<T> all = definition.rows();
        if (query == null || query.isBlank()) {
            return all;
        }
        String needle = query.strip().toLowerCase(Locale.ROOT);
        return all.stream()
                .filter(row -> definition.searchableText(row).toLowerCase(Locale.ROOT).contains(needle))
                .toList();
    }
}
