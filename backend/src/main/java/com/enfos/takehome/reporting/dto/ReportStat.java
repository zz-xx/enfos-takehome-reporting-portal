package com.enfos.takehome.reporting.dto;

import java.util.Objects;

/**
 * One headline figure about a report, shown on its landing-page card.
 *
 * <p>Each report decides for itself which figures are worth surfacing, which is what keeps the
 * registry uniform. A status-specific field on {@link ReportSummary} would not work — Departments
 * has no status dimension at all — whereas a generic list lets Departments describe itself with
 * locations and headcount while Users describes itself with employment status.
 *
 * <p>{@code value} is a string rather than a number so a report can express a composite figure
 * such as {@code "Engineering · 143"} without a second field or a second endpoint.
 *
 * <p>Note that these are landing-page <em>context</em>, not analytics. A report remains one
 * browsable table of records; §2 of the assessment explicitly invites surfacing useful context
 * per report.
 *
 * @param label short caption, e.g. {@code "On leave"}
 * @param value the figure as displayed, e.g. {@code "54"} or {@code "Engineering · 143"}
 * @param tone  how it should read — see {@link StatTone}
 */
public record ReportStat(String label, String value, StatTone tone) {

    public ReportStat {
        Objects.requireNonNull(label, "label");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(tone, "tone");
    }

    /**
     * Convenience factory for the common case of a plain count.
     *
     * @param label short caption
     * @param value the count
     * @param tone  how it should read
     * @return the stat, with {@code value} rendered as a decimal string
     */
    public static ReportStat of(String label, long value, StatTone tone) {
        return new ReportStat(label, Long.toString(value), tone);
    }
}
