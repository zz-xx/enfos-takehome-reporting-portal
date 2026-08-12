package com.enfos.takehome.reporting.data;

import com.enfos.takehome.reporting.domain.Department;
import com.enfos.takehome.reporting.domain.Project;
import com.enfos.takehome.reporting.domain.ProjectMember;
import com.enfos.takehome.reporting.domain.ProjectRole;
import com.enfos.takehome.reporting.domain.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Tests the generated dataset's guarantees.
 *
 * <p>These assertions deliberately recompute each invariant from the returned data rather than
 * trusting the generator's own internal validation. Otherwise they would only be testing that
 * validation was called, and would keep passing if a check were quietly weakened.
 *
 * <p>No Spring context is involved: {@link MockDataGenerator} is a plain class precisely so that
 * this suite runs in milliseconds.
 */
class MockDataGeneratorTest {

    /** Pinning the clock makes generated dates, not just ids and names, deterministic. */
    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-01-15T10:00:00Z"), ZoneOffset.UTC);

    private static final long SEED = 42L;

    private SeedData generate() {
        return new MockDataGenerator(SEED, FIXED_CLOCK).generate(18, 750, 120);
    }

    @Test
    @DisplayName("generates exactly the requested number of rows")
    void generatesRequestedSizes() {
        SeedData data = generate();

        assertThat(data.departments()).hasSize(18);
        assertThat(data.users()).hasSize(750);
        assertThat(data.projects()).hasSize(120);
        assertThat(data.projectMembers()).isNotEmpty();
    }

    @Test
    @DisplayName("same seed and clock produce byte-identical data")
    void isDeterministic() {
        SeedData first = new MockDataGenerator(SEED, FIXED_CLOCK).generate(18, 750, 120);
        SeedData second = new MockDataGenerator(SEED, FIXED_CLOCK).generate(18, 750, 120);

        assertThat(first).isEqualTo(second);
    }

    @Test
    @DisplayName("a different seed produces different data")
    void differentSeedChangesTheData() {
        SeedData first = new MockDataGenerator(SEED, FIXED_CLOCK).generate(18, 750, 120);
        SeedData other = new MockDataGenerator(SEED + 1, FIXED_CLOCK).generate(18, 750, 120);

        assertThat(first.users()).isNotEqualTo(other.users());
    }

    @Test
    @DisplayName("employee counts sum to the total user count")
    void employeeCountsSumToUserCount() {
        // The invariant that decided the single-home-department model: were users members of
        // several departments, this sum would be a multiple of headcount and the Departments
        // report would appear to contradict the Users report.
        SeedData data = generate();

        Map<String, Long> headcountByDepartment = data.users().stream()
                .collect(Collectors.groupingBy(User::departmentId, Collectors.counting()));

        assertThat(headcountByDepartment.values().stream().mapToLong(Long::longValue).sum())
                .isEqualTo(data.users().size());
        assertThat(headcountByDepartment).hasSize(data.departments().size());
    }

    @Test
    @DisplayName("every foreign key resolves")
    void everyForeignKeyResolves() {
        SeedData data = generate();
        Set<String> departmentIds = data.departments().stream()
                .map(Department::departmentId).collect(Collectors.toSet());
        Set<String> userIds = data.users().stream()
                .map(User::userId).collect(Collectors.toSet());

        assertThat(data.users()).allSatisfy(user ->
                assertThat(departmentIds).contains(user.departmentId()));
        assertThat(data.projects()).allSatisfy(project -> {
            assertThat(departmentIds).contains(project.departmentId());
            assertThat(userIds).contains(project.ownerId());
        });
        assertThat(data.projectMembers()).allSatisfy(member ->
                assertThat(userIds).contains(member.userId()));
    }

    @Test
    @DisplayName("every department is managed by one of its own members")
    void managersComeFromTheirOwnDepartment() {
        SeedData data = generate();
        Map<String, User> usersById = data.users().stream()
                .collect(Collectors.toMap(User::userId, Function.identity()));

        assertThat(data.departments()).allSatisfy(department -> {
            assertThat(department.managerId()).isNotNull();
            User manager = usersById.get(department.managerId());
            assertThat(manager).isNotNull();
            assertThat(manager.departmentId()).isEqualTo(department.departmentId());
        });
    }

    @Test
    @DisplayName("each project's owner is staffed on it as LEAD, and is the only LEAD")
    void ownerIsTheSoleLead() {
        SeedData data = generate();
        Map<String, java.util.List<ProjectMember>> membersByProject = data.projectMembers().stream()
                .collect(Collectors.groupingBy(ProjectMember::projectId));

        assertThat(data.projects()).allSatisfy(project -> {
            var leads = membersByProject.getOrDefault(project.projectId(), java.util.List.of()).stream()
                    .filter(member -> member.projectRole() == ProjectRole.LEAD)
                    .map(ProjectMember::userId)
                    .toList();
            assertThat(leads).containsExactly(project.ownerId());
        });
    }

    @Test
    @DisplayName("end date is present exactly when the project is closed")
    void endDateTracksStatus() {
        SeedData data = generate();

        assertThat(data.projects()).allSatisfy(project -> {
            if (project.status().isOpen()) {
                assertThat(project.endDate()).isNull();
            } else {
                assertThat(project.endDate())
                        .isNotNull()
                        .isAfterOrEqualTo(project.startDate());
            }
        });
    }

    @Test
    @DisplayName("no project has a duplicate member and email addresses are unique")
    void identifiersAreUnique() {
        SeedData data = generate();

        assertThat(data.users()).extracting(User::email).doesNotHaveDuplicates();
        assertThat(data.users()).extracting(User::userId).doesNotHaveDuplicates();
        assertThat(data.projects()).extracting(Project::projectId).doesNotHaveDuplicates();
        assertThat(data.projectMembers())
                .extracting(member -> member.projectId() + "|" + member.userId())
                .doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("headcount is weighted, not spread evenly across departments")
    void headcountIsWeighted() {
        // Uniform department sizes are the clearest sign of synthetic data, so the weighting is
        // a property worth protecting against a regression.
        SeedData data = generate();

        Map<String, Long> headcount = data.users().stream()
                .collect(Collectors.groupingBy(User::departmentId, Collectors.counting()));
        long largest = headcount.values().stream().max(Comparator.naturalOrder()).orElseThrow();
        long smallest = headcount.values().stream().min(Comparator.naturalOrder()).orElseThrow();

        assertThat(smallest).isPositive();
        assertThat(largest).isGreaterThan(smallest * 5);
    }

    @Test
    @DisplayName("departments are interleaved across the user list, and ids stay sequential")
    void departmentsAreInterleaved() {
        // Generating department by department would put all 143 Engineering people at
        // USR-0001..USR-0143, so the first page of the Users report would show one department
        // repeated and the column would look hard-coded.
        SeedData data = generate();

        long distinctInFirstPage = data.users().subList(0, 50).stream()
                .map(User::departmentId)
                .distinct()
                .count();
        assertThat(distinctInFirstPage).isGreaterThan(8);

        assertThat(data.users().get(0).userId()).isEqualTo("USR-0001");
        assertThat(data.users().get(749).userId()).isEqualTo("USR-0750");
    }

    @Test
    @DisplayName("projects draw members from beyond their lead department")
    void projectsAreCrossFunctional() {
        // Backs the derived project-to-department many-to-many: if every team were drawn purely
        // from the lead department, departmentsInvolved would always be 1 and the column useless.
        SeedData data = generate();
        Map<String, String> departmentByUser = data.users().stream()
                .collect(Collectors.toMap(User::userId, User::departmentId));

        long crossFunctional = data.projectMembers().stream()
                .collect(Collectors.groupingBy(ProjectMember::projectId,
                        Collectors.mapping(member -> departmentByUser.get(member.userId()),
                                Collectors.toSet())))
                .values().stream()
                .filter(departments -> departments.size() > 1)
                .count();

        assertThat(crossFunctional).isGreaterThan(data.projects().size() / 2);
    }

    @Test
    @DisplayName("rejects a request it cannot satisfy")
    void rejectsUnsatisfiableRequests() {
        MockDataGenerator generator = new MockDataGenerator(SEED, FIXED_CLOCK);

        // Fewer users than departments would leave a department empty, breaking both the manager
        // back-fill and the employeeCount > 0 guarantee.
        assertThatThrownBy(() -> generator.generate(18, 5, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("must be at least");

        assertThatThrownBy(() -> generator.generate(0, 100, 10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("department count is capped at the seed catalog size")
    void departmentCountIsCapped() {
        SeedData data = new MockDataGenerator(SEED, FIXED_CLOCK).generate(9999, 750, 20);

        assertThat(data.departments()).hasSize(SeedCatalog.DEPARTMENTS.size());
    }

    @Test
    @DisplayName("generation timestamp comes from the injected clock")
    void timestampComesFromTheClock() {
        assertThat(generate().generatedAt()).isEqualTo(FIXED_CLOCK.instant());
    }
}
