package com.enfos.takehome.reporting.domain;

import java.util.Objects;

/**
 * An organisational unit.
 *
 * <p>Corresponds to a {@code department} table in the relational schema this model mirrors. Note
 * that {@code employeeCount} is deliberately <em>not</em> a field here: it is derived at request
 * time by counting users whose home department is this one. Storing it would create a second copy
 * of a fact that already exists in the user data, and the two would eventually disagree.
 *
 * @param departmentId stable identifier, e.g. {@code "DEP-001"}
 * @param name         display name, unique across departments
 * @param location     primary office location
 * @param costCenter   finance cost-centre code
 * @param managerId    id of the {@link User} who manages this department; {@code null} only during
 *                     generation, before managers are back-filled — department and user reference
 *                     each other, so one of the two has to be resolved on a second pass
 */
public record Department(
        String departmentId,
        String name,
        String location,
        String costCenter,
        String managerId) {

    public Department {
        Objects.requireNonNull(departmentId, "departmentId");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(location, "location");
        Objects.requireNonNull(costCenter, "costCenter");
        // managerId is intentionally nullable — see the class javadoc.
    }

    /**
     * Returns a copy of this department with the given manager assigned.
     *
     * <p>Exists because departments are created before any users exist, so the manager reference
     * can only be resolved on a second pass. Records are immutable, so "updating" means rebuilding.
     *
     * @param newManagerId id of the managing user
     * @return a new {@code Department} identical to this one but with the manager set
     */
    public Department withManagerId(String newManagerId) {
        return new Department(departmentId, name, location, costCenter, newManagerId);
    }
}
