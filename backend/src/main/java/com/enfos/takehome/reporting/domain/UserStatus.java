package com.enfos.takehome.reporting.domain;

/**
 * Employment status of a {@link User}.
 *
 * <p>Modelled as an enum rather than a free-text string so that invalid states are unrepresentable
 * and the set of possible values is discoverable from the type alone.
 */
public enum UserStatus {

    /** Currently employed and working. */
    ACTIVE,

    /** No longer with the organisation; retained for historical reporting. */
    INACTIVE,

    /** Employed but temporarily away (sabbatical, parental leave, extended absence). */
    ON_LEAVE,

    /** Accepted an offer but has not started yet. */
    PENDING
}
