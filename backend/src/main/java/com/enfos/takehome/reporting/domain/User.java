package com.enfos.takehome.reporting.domain;

import java.time.LocalDate;
import java.util.Objects;

/**
 * A person in the system.
 *
 * <p>Corresponds to an {@code app_user} table in the relational schema this model mirrors — named
 * {@code app_user} rather than {@code user} because {@code USER} is a reserved word in most SQL
 * dialects.
 *
 * <p>Each user has exactly <strong>one home department</strong>. That is a deliberate modelling
 * decision, not a simplification: multi-department membership would make the sum of every
 * department's employee count a multiple of headcount, which reads as a bug on the Departments
 * report. Users may, however, be staffed on many projects — see {@link ProjectMember}.
 *
 * @param userId       stable identifier, e.g. {@code "USR-0001"}
 * @param name         full display name
 * @param email        unique work email address
 * @param role         job title, drawn from the vocabulary of the user's department
 * @param status       employment status
 * @param createdDate  the date the record was created, i.e. roughly the hire date
 * @param departmentId id of the user's home {@link Department}
 */
public record User(
        String userId,
        String name,
        String email,
        String role,
        UserStatus status,
        LocalDate createdDate,
        String departmentId) {

    public User {
        Objects.requireNonNull(userId, "userId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(createdDate, "createdDate");
        Objects.requireNonNull(departmentId, "departmentId");
    }
}
