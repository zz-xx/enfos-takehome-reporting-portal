package com.enfos.takehome.reporting.dto;

import java.util.List;

/**
 * The uniform response shape for every list endpoint.
 *
 * <p>Returning {@code {"data": [...], "meta": {...}}} rather than a bare JSON array is a deliberate
 * choice made up front. A bare array cannot carry pagination metadata, so adding paging later would
 * be a breaking change for every client. Wrapping costs nothing now and removes that cliff.
 *
 * <p>Applied consistently, including to {@code GET /api/reports} where pagination is not
 * meaningful, so that clients can parse every list response with the same code path.
 *
 * @param data the rows for this page
 * @param meta pagination metadata describing the whole result set
 * @param <T>  the row type
 */
public record ReportEnvelope<T>(List<T> data, PageMeta meta) {

    /**
     * Wraps a complete, unpaginated collection.
     *
     * @param data all rows
     * @param <T>  the row type
     * @return an envelope whose metadata describes a single full page
     */
    public static <T> ReportEnvelope<T> ofAll(List<T> data) {
        return new ReportEnvelope<>(data, PageMeta.of(data.size(), 0, Math.max(data.size(), 1)));
    }
}
