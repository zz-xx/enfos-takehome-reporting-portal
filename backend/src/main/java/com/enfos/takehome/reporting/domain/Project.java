package com.enfos.takehome.reporting.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A unit of work, active or historical.
 *
 * <p>Corresponds to a {@code project} table in the relational schema this model mirrors.
 *
 * <p>A project has one <em>lead</em> department (the owning cost centre, which is what the
 * Projects report's "Department" column shows) but may in practice involve people from
 * several departments. That second, many-to-many relationship is not stored — it is derived from
 * the home departments of the project's members, which keeps it consistent by construction.
 *
 * @param projectId    stable identifier, e.g. {@code "PRJ-0001"}
 * @param name         display name
 * @param status       lifecycle status
 * @param startDate    the date work began, or is scheduled to begin
 * @param endDate      the date work finished; {@code null} exactly when {@link ProjectStatus#isOpen()}
 * @param ownerId      id of the {@link User} accountable for the project
 * @param departmentId id of the lead {@link Department}
 */
public record Project(
        String projectId,
        String name,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate,
        String ownerId,
        String departmentId) {

    public Project {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(ownerId, "ownerId");
        Objects.requireNonNull(departmentId, "departmentId");
        // endDate is intentionally nullable — null means "still open".
        if (endDate != null && endDate.isBefore(startDate)) {
            throw new IllegalArgumentException(
                    "endDate %s precedes startDate %s for project %s"
                            .formatted(endDate, startDate, projectId));
        }
    }
}
