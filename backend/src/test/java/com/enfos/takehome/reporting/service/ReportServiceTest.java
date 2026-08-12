package com.enfos.takehome.reporting.service;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.exception.ReportNotFoundException;
import com.enfos.takehome.reporting.report.ReportDefinition;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the search and pagination logic that every report shares.
 *
 * <p>Runs against a purpose-built fake report of ten known rows rather than the real dataset, so
 * that page boundaries are obvious by inspection and the assertions do not shift if the generated
 * data changes.
 *
 * <p>No Spring context, no mocking framework — the service takes its collaborators through its
 * constructor, so a test can simply hand it what it needs. That is the practical payoff of
 * constructor injection over field injection.
 */
class ReportServiceTest {

    private static final Instant GENERATED_AT = Instant.parse("2026-01-15T10:00:00Z");

    /** Row type emitted by the fake report. */
    private record Row(String label) {}

    /**
     * A minimal report over a fixed list of strings.
     *
     * <p>Rows alternate {@code alpha-n} / {@code beta-n} so that matches for "alpha" are spread
     * across page boundaries — which is what makes the filter-before-paginate test meaningful.
     */
    private static final class FakeReport implements ReportDefinition<String, Row> {

        private final String id;
        private final List<String> values;

        private FakeReport(String id, List<String> values) {
            this.id = id;
            this.values = values;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String name() {
            return "Fake " + id;
        }

        @Override
        public String description() {
            return "A fake report for testing";
        }

        @Override
        public List<String> rows() {
            return values;
        }

        @Override
        public String searchableText(String row) {
            return row;
        }

        @Override
        public Row toRow(String row) {
            return new Row(row);
        }
    }

    private static final List<String> TEN_ROWS = List.of(
            "alpha-1", "beta-1", "alpha-2", "beta-2", "alpha-3",
            "beta-3", "alpha-4", "beta-4", "alpha-5", "beta-5");

    private static ReportService serviceWith(ReportDefinition<?, ?>... definitions) {
        SeedData emptyDataset =
                new SeedData(List.of(), List.of(), List.of(), List.of(), GENERATED_AT);
        return new ReportService(List.of(definitions), emptyDataset);
    }

    private static ReportService defaultService() {
        return serviceWith(new FakeReport("things", TEN_ROWS));
    }

    /**
     * Re-types the envelope's rows so AssertJ's varargs assertions can be used against them.
     *
     * <p>{@code ReportEnvelope<?>} exposes {@code List<?>}, whose element type is a capture rather
     * than a nameable type, and {@code containsExactly} cannot accept values for it.
     */
    private static List<Object> rowsOf(ReportEnvelope<?> envelope) {
        return List.copyOf(envelope.data());
    }

    @Nested
    @DisplayName("registry")
    class Registry {

        @Test
        @DisplayName("summarises every registered report")
        void summarisesEveryReport() {
            ReportService service = serviceWith(
                    new FakeReport("things", TEN_ROWS),
                    new FakeReport("others", List.of("x")));

            List<ReportSummary> summaries = service.listReports();

            assertThat(summaries).extracting(ReportSummary::id)
                    .containsExactly("things", "others");
            assertThat(summaries).extracting(ReportSummary::rowCount)
                    .containsExactly(10, 1);
            assertThat(summaries).allSatisfy(summary ->
                    assertThat(summary.lastUpdated()).isEqualTo(GENERATED_AT));
        }

        @Test
        @DisplayName("preserves the order the definitions were injected in")
        void preservesInjectionOrder() {
            ReportService service = serviceWith(
                    new FakeReport("c", List.of("1")),
                    new FakeReport("a", List.of("1")),
                    new FakeReport("b", List.of("1")));

            assertThat(service.reportIds()).containsExactly("c", "a", "b");
        }

        @Test
        @DisplayName("refuses to start if two reports claim the same id")
        void rejectsDuplicateIds() {
            // Would otherwise silently shadow one report, which is far harder to diagnose later.
            assertThatThrownBy(() -> serviceWith(
                    new FakeReport("dup", List.of("1")),
                    new FakeReport("dup", List.of("2"))))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("dup");
        }

        @Test
        @DisplayName("an unknown report id reports which ids would have worked")
        void unknownReportIsRejected() {
            ReportService service = defaultService();

            assertThatThrownBy(() -> service.fetchPage("nope", null, 0, 10))
                    .isInstanceOf(ReportNotFoundException.class)
                    .satisfies(thrown -> assertThat(((ReportNotFoundException) thrown).getAvailableReports())
                            .containsExactly("things"));
        }
    }

    @Nested
    @DisplayName("pagination")
    class Pagination {

        @Test
        @DisplayName("returns the first page and reports that more exist")
        void firstPage() {
            ReportEnvelope<?> page = defaultService().fetchPage("things", null, 0, 4);

            assertThat(rowsOf(page)).containsExactly(
                    new Row("alpha-1"), new Row("beta-1"), new Row("alpha-2"), new Row("beta-2"));
            assertThat(page.meta().total()).isEqualTo(10);
            assertThat(page.meta().totalPages()).isEqualTo(3);
            assertThat(page.meta().hasNext()).isTrue();
        }

        @Test
        @DisplayName("returns the remainder on the final, partial page")
        void lastPartialPage() {
            ReportEnvelope<?> page = defaultService().fetchPage("things", null, 2, 4);

            assertThat(rowsOf(page)).containsExactly(new Row("alpha-5"), new Row("beta-5"));
            assertThat(page.meta().hasNext()).isFalse();
        }

        @Test
        @DisplayName("a page past the end is empty but still reports the true total")
        void pageBeyondTheEnd() {
            // An out-of-range page is a valid empty slice of a real resource, not an error.
            ReportEnvelope<?> page = defaultService().fetchPage("things", null, 99, 10);

            assertThat(page.data()).isEmpty();
            assertThat(page.meta().total()).isEqualTo(10);
            assertThat(page.meta().hasNext()).isFalse();
        }

        @Test
        @DisplayName("a very large page index does not overflow into a negative offset")
        void hugePageIndexIsSafe() {
            // page * size is computed as a long precisely so this cannot wrap around.
            ReportEnvelope<?> page = defaultService().fetchPage("things", null, Integer.MAX_VALUE, 200);

            assertThat(page.data()).isEmpty();
            assertThat(page.meta().total()).isEqualTo(10);
        }

        @Test
        @DisplayName("a page larger than the dataset returns everything")
        void oversizedPage() {
            ReportEnvelope<?> page = defaultService().fetchPage("things", null, 0, 200);

            assertThat(page.data()).hasSize(10);
            assertThat(page.meta().totalPages()).isEqualTo(1);
            assertThat(page.meta().hasNext()).isFalse();
        }
    }

    @Nested
    @DisplayName("search")
    class Search {

        @Test
        @DisplayName("filters before paginating, so meta.total is the filtered count")
        void filtersBeforePaginating() {
            // The distinguishing test. Matches sit at indices 0, 2, 4, 6, 8 — so paginating first
            // and filtering afterwards would return a single row here and a total of 10.
            ReportEnvelope<?> page = defaultService().fetchPage("things", "alpha", 0, 2);

            assertThat(rowsOf(page)).containsExactly(new Row("alpha-1"), new Row("alpha-2"));
            assertThat(page.meta().total()).isEqualTo(5);
            assertThat(page.meta().totalPages()).isEqualTo(3);
            assertThat(page.meta().hasNext()).isTrue();
        }

        @Test
        @DisplayName("paginates within the filtered result set")
        void paginatesTheFilteredSet() {
            ReportEnvelope<?> page = defaultService().fetchPage("things", "alpha", 2, 2);

            assertThat(rowsOf(page)).containsExactly(new Row("alpha-5"));
            assertThat(page.meta().total()).isEqualTo(5);
            assertThat(page.meta().hasNext()).isFalse();
        }

        @Test
        @DisplayName("matches regardless of case")
        void isCaseInsensitive() {
            ReportEnvelope<?> page = defaultService().fetchPage("things", "ALPHA", 0, 10);

            assertThat(page.meta().total()).isEqualTo(5);
        }

        @Test
        @DisplayName("treats null, empty and whitespace queries as no filter")
        void blankQueriesAreIgnored() {
            ReportService service = defaultService();

            assertThat(service.fetchPage("things", null, 0, 10).meta().total()).isEqualTo(10);
            assertThat(service.fetchPage("things", "", 0, 10).meta().total()).isEqualTo(10);
            assertThat(service.fetchPage("things", "   ", 0, 10).meta().total()).isEqualTo(10);
        }

        @Test
        @DisplayName("no matches yields an empty page rather than an error")
        void noMatches() {
            // This is the path that produces the table view's required empty state.
            ReportEnvelope<?> page = defaultService().fetchPage("things", "gamma", 0, 10);

            assertThat(page.data()).isEmpty();
            assertThat(page.meta().total()).isZero();
            assertThat(page.meta().totalPages()).isZero();
            assertThat(page.meta().hasNext()).isFalse();
        }
    }
}
