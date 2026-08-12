package com.enfos.takehome.reporting.dto;

/**
 * Pagination metadata accompanying every list response.
 *
 * <p>{@code totalPages} and {@code hasNext} are derived rather than supplied by the caller. They
 * are included even though a client could compute them from the other three fields, because
 * off-by-one errors in that arithmetic are a classic source of infinite-scroll bugs — the server
 * already knows the answer, so it should say it.
 *
 * <p>When a search filter is applied, {@code total} is the size of the <em>filtered</em> result
 * set, not of the underlying report.
 *
 * @param total      number of rows matching the request, ignoring pagination
 * @param page       zero-based index of the page returned
 * @param size       maximum rows per page
 * @param totalPages number of pages available at this page size
 * @param hasNext    whether another page exists after this one
 */
public record PageMeta(int total, int page, int size, int totalPages, boolean hasNext) {

    /**
     * Derives the metadata for a page of results.
     *
     * @param total total matching rows
     * @param page  zero-based page index requested
     * @param size  page size requested; must be positive
     * @return the populated metadata
     */
    public static PageMeta of(int total, int page, int size) {
        int totalPages = size <= 0 ? 0 : (total + size - 1) / size;
        boolean hasNext = (long) (page + 1) * size < total;
        return new PageMeta(total, page, size, totalPages, hasNext);
    }
}
