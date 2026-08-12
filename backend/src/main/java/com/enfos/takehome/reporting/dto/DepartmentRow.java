package com.enfos.takehome.reporting.dto;

/**
 * One row of the Departments report.
 *
 * <p>{@code employeeCount} is the required column that motivated much of the data model. It is
 * derived by counting users whose home department is this one, never stored — two copies of the
 * same fact would eventually disagree, and a Departments report that contradicts the Users report
 * is worse than one that is merely incomplete.
 *
 * @param departmentId  stable identifier
 * @param name          display name
 * @param manager       resolved name of the managing user
 * @param employeeCount number of users whose home department this is (derived)
 * @param location      primary office
 * @param projectCount  number of projects this department leads (derived, added beyond the
 *                      required columns)
 */
public record DepartmentRow(
        String departmentId,
        String name,
        String manager,
        int employeeCount,
        String location,
        int projectCount) {
}
