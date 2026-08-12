package com.enfos.takehome.reporting.dto;

import com.enfos.takehome.reporting.domain.UserStatus;

import java.time.LocalDate;

/**
 * One row of the Users report.
 *
 * <p>Flattened for display: where the domain {@link com.enfos.takehome.reporting.domain.User} holds
 * a {@code departmentId}, this holds the resolved department <em>name</em>. That translation is
 * what the reporting layer exists to do, and keeping it in a separate type stops the internal model
 * from leaking into the API contract.
 *
 * <p>{@code status} is serialised as its enum name ({@code "ON_LEAVE"}) rather than a
 * human-readable label. Presentation formatting belongs to the frontend, which can render a badge
 * and localise the wording; baking English into the API would prevent that.
 *
 * @param userId       stable identifier
 * @param name         full name
 * @param email        work email address
 * @param role         job title
 * @param department   resolved name of the user's home department (added beyond the required
 *                     columns, so the org relationships are visible in this report)
 * @param status       employment status
 * @param createdDate  record creation date, ISO-8601
 * @param projectCount how many projects the user is staffed on (derived from the join table)
 */
public record UserRow(
        String userId,
        String name,
        String email,
        String role,
        String department,
        UserStatus status,
        LocalDate createdDate,
        int projectCount) {
}
