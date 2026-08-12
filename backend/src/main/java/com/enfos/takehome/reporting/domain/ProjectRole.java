package com.enfos.takehome.reporting.domain;

/**
 * The role a {@link User} plays on a particular {@link Project}.
 *
 * <p>This is an attribute of the user-to-project relationship rather than of either entity, which
 * is what makes {@link ProjectMember} a join table with payload rather than a bare link table.
 */
public enum ProjectRole {

    /** Accountable for delivery. Exactly one per project, always the project's owner. */
    LEAD,

    /** Does the work. */
    CONTRIBUTOR,

    /** Advisory or approval capacity, typically part-time. */
    REVIEWER
}
