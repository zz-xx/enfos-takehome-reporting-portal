package com.enfos.takehome.reporting.data;

import com.enfos.takehome.reporting.domain.Department;
import com.enfos.takehome.reporting.domain.Project;
import com.enfos.takehome.reporting.domain.ProjectMember;
import com.enfos.takehome.reporting.domain.User;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The complete generated dataset, produced once at startup and thereafter read-only.
 *
 * <p>Deliberately holds only the raw collections. Lookup indexes are built by the individual
 * repositories rather than here, because each repository knows its own access patterns and that is
 * where a real database's indexes would conceptually live.
 *
 * <p>All collections are defensively copied to unmodifiable lists on construction. That matters
 * because this object is shared by every request thread: singleton-scoped Spring beans hold a
 * reference to it, and immutability is what makes that safe without any synchronisation.
 *
 * @param departments    all departments
 * @param users          all users
 * @param projects       all projects
 * @param projectMembers all user-to-project staffing rows
 * @param generatedAt    when this dataset was built; surfaced as each report's {@code lastUpdated},
 *                       standing in for what would be an ETL refresh timestamp in production
 */
public record SeedData(
        List<Department> departments,
        List<User> users,
        List<Project> projects,
        List<ProjectMember> projectMembers,
        Instant generatedAt) {

    public SeedData {
        departments = List.copyOf(Objects.requireNonNull(departments, "departments"));
        users = List.copyOf(Objects.requireNonNull(users, "users"));
        projects = List.copyOf(Objects.requireNonNull(projects, "projects"));
        projectMembers = List.copyOf(Objects.requireNonNull(projectMembers, "projectMembers"));
        Objects.requireNonNull(generatedAt, "generatedAt");
    }

    /**
     * A one-line summary for startup logging.
     *
     * @return counts of each collection
     */
    public String summary() {
        return "%d departments, %d users, %d projects, %d project memberships"
                .formatted(departments.size(), users.size(), projects.size(), projectMembers.size());
    }
}
