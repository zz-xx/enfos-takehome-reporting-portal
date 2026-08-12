package com.enfos.takehome.reporting.domain;

/**
 * Lifecycle status of a {@link Project}.
 *
 * <p>The {@link #isOpen()} predicate is the single source of truth for whether a project should
 * have an end date. Both the data generator and its invariant checks consult it, so the rule
 * "open projects have no end date" is defined in exactly one place.
 */
public enum ProjectStatus {

    /** Approved but not yet started. */
    PLANNING,

    /** Currently underway. */
    ACTIVE,

    /** Started, then paused; expected to resume. */
    ON_HOLD,

    /** Finished successfully. */
    COMPLETED,

    /** Abandoned before completion. */
    CANCELLED;

    /**
     * Whether the project is still open, i.e. has no end date yet.
     *
     * @return {@code true} for {@link #PLANNING}, {@link #ACTIVE} and {@link #ON_HOLD}
     */
    public boolean isOpen() {
        return this == PLANNING || this == ACTIVE || this == ON_HOLD;
    }
}
