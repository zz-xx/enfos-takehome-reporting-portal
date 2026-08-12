package com.enfos.takehome.reporting.domain;

import java.util.Objects;

/**
 * The staffing of one {@link User} onto one {@link Project}.
 *
 * <p>This is the join table realising the genuine many-to-many relationship in the model: a person
 * works on several projects, and a project is staffed by several people. It carries its own
 * attributes ({@code projectRole}, {@code allocationPercent}), which is what distinguishes it from
 * a bare link table — those facts belong to the <em>relationship</em>, not to either entity.
 *
 * <p>The pair {@code (projectId, userId)} is the composite primary key; a user appears at most once
 * per project.
 *
 * @param projectId         id of the {@link Project}
 * @param userId            id of the {@link User}
 * @param projectRole       the role this user plays on this project
 * @param allocationPercent share of the user's time committed to this project, 1–100
 */
public record ProjectMember(
        String projectId,
        String userId,
        ProjectRole projectRole,
        int allocationPercent) {

    public ProjectMember {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(projectRole, "projectRole");
        if (allocationPercent < 1 || allocationPercent > 100) {
            throw new IllegalArgumentException(
                    "allocationPercent must be 1-100 but was " + allocationPercent);
        }
    }
}
