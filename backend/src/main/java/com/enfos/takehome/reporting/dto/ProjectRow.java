package com.enfos.takehome.reporting.dto;

import com.enfos.takehome.reporting.domain.ProjectStatus;

import java.time.LocalDate;

/**
 * One row of the Projects report.
 *
 * <p>{@code endDate} is {@code null} for projects that are still open, and is serialised as
 * explicit {@code null} rather than omitted so the frontend can distinguish "no end date yet" from
 * "field missing".
 *
 * <p>{@code departmentsInvolved} is the derived second many-to-many: a project formally belongs to
 * one lead department, but its team is drawn from wherever the right people are. Counting the
 * distinct home departments of its members surfaces cross-functional work without needing a stored
 * project-to-department join table.
 *
 * @param projectId           stable identifier
 * @param name                display name
 * @param department          resolved name of the lead department
 * @param owner               resolved name of the accountable user
 * @param status              lifecycle status
 * @param startDate           when work began or is scheduled to begin
 * @param endDate             when work finished; {@code null} while the project is open
 * @param teamSize            number of people staffed on the project (derived)
 * @param departmentsInvolved distinct home departments across the team (derived)
 */
public record ProjectRow(
        String projectId,
        String name,
        String department,
        String owner,
        ProjectStatus status,
        LocalDate startDate,
        LocalDate endDate,
        int teamSize,
        int departmentsInvolved) {
}
