package com.enfos.takehome.reporting.dto;

import java.time.Instant;
import java.util.List;

/**
 * Landing-page metadata for one report — what the report picker renders as a card.
 *
 * <p>{@code rowCount} and {@code lastUpdated} answer the two questions a reader has before opening
 * a report — how much is in it, and whether it is current. They also give the landing-page search
 * something meaningful to filter against.
 *
 * @param id          URL segment identifying the report, e.g. {@code "users"}
 * @param name        display title
 * @param description one-line summary shown beneath the title
 * @param rowCount    how many rows the report currently contains
 * @param lastUpdated when the underlying data was last refreshed. Here that is the moment the mock
 *                    dataset was generated at startup; in a system backed by real data it would be
 *                    the last successful ETL run
 * @param stats       headline figures the report chose to surface; may be empty
 */
public record ReportSummary(
        String id,
        String name,
        String description,
        int rowCount,
        Instant lastUpdated,
        List<ReportStat> stats) {

    public ReportSummary {
        stats = List.copyOf(stats);
    }
}
