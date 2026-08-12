package com.enfos.takehome.reporting.data;

import com.enfos.takehome.reporting.data.SeedCatalog.DepartmentSeed;
import com.enfos.takehome.reporting.domain.Department;
import com.enfos.takehome.reporting.domain.Project;
import com.enfos.takehome.reporting.domain.ProjectMember;
import com.enfos.takehome.reporting.domain.ProjectRole;
import com.enfos.takehome.reporting.domain.ProjectStatus;
import com.enfos.takehome.reporting.domain.User;
import com.enfos.takehome.reporting.domain.UserStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Builds the in-memory dataset the reports are served from.
 *
 * <p>Deliberately <strong>not</strong> a Spring bean. It is a plain class with an explicit
 * constructor so it can be unit-tested without starting an application context; a
 * {@code @Configuration} class turns its output into the {@code SeedData} bean.
 *
 * <h2>Determinism</h2>
 * Given the same {@code seed} and the same {@link Clock}, this generator produces byte-identical
 * output on every run and on every machine. That matters for three reasons: tests can assert exact
 * counts, screenshots stay accurate, and a demo recording matches what a reviewer sees. Dates are
 * derived from the injected clock rather than {@code LocalDate.now()} precisely so that tests can
 * pin them.
 *
 * <h2>Why generate rather than ship a fixture file</h2>
 * The three datasets reference each other: a project's owner must be a real user, a user's
 * department must be a real department, and every department's employee count must agree with the
 * user rows. Generation makes those guarantees <em>structural</em> — owners are drawn from the user
 * list, so they cannot dangle. A hand-authored fixture would require maintaining ~900 rows of
 * cross-references by hand, and would drift.
 *
 * <h2>Ordering</h2>
 * {@code department.manager_id} references a user while {@code app_user.department_id} references a
 * department — a circular foreign key. Departments are therefore created without managers, users
 * are assigned to them, and managers are back-filled on a second pass.
 */
public final class MockDataGenerator {

    private static final Logger log = LoggerFactory.getLogger(MockDataGenerator.class);

    /** Longest history a generated user or project can have. */
    private static final int MAX_TENURE_DAYS = 365 * 6;

    /** Closed projects start at least this long ago, so their durations look plausible. */
    private static final int MIN_CLOSED_PROJECT_AGE_DAYS = 60;

    private final Random random;
    private final Clock clock;

    /**
     * @param seed  fixed RNG seed; the same seed always yields the same dataset
     * @param clock supplies "today"; injectable so tests can pin generated dates
     */
    public MockDataGenerator(long seed, Clock clock) {
        this.random = new Random(seed);
        this.clock = clock;
    }

    /**
     * Generates a complete, internally consistent dataset.
     *
     * @param departmentCount how many departments to create; capped at the catalog size
     * @param userCount       how many users to create; must be at least {@code departmentCount}
     * @param projectCount    how many projects to create
     * @return the generated dataset, already validated against every documented invariant
     * @throws IllegalArgumentException if the requested sizes are not satisfiable
     * @throws IllegalStateException    if a generated dataset violates an invariant, which would
     *                                  indicate a bug in this class
     */
    public SeedData generate(int departmentCount, int userCount, int projectCount) {
        int deptCount = Math.min(departmentCount, SeedCatalog.DEPARTMENTS.size());
        validateRequest(deptCount, userCount, projectCount);

        long startedAt = System.nanoTime();

        List<Department> departments = buildDepartments(deptCount);
        int[] headcount = apportionHeadcount(deptCount, userCount);

        Map<String, List<User>> usersByDepartment = new LinkedHashMap<>();
        List<User> users = buildUsers(departments, headcount, usersByDepartment);

        departments = assignManagers(departments, usersByDepartment);

        List<Project> projects = buildProjects(projectCount, departments, headcount, usersByDepartment);
        List<ProjectMember> members = buildProjectMembers(projects, users, usersByDepartment);

        SeedData data = new SeedData(departments, users, projects, members, clock.instant());
        validate(data);

        log.debug("Generated dataset in {} ms: {}",
                (System.nanoTime() - startedAt) / 1_000_000, data.summary());
        return data;
    }

    // ------------------------------------------------------------------
    // Step 1 — departments (managers left null; see class javadoc)
    // ------------------------------------------------------------------

    private List<Department> buildDepartments(int deptCount) {
        List<Department> departments = new ArrayList<>(deptCount);
        for (int i = 0; i < deptCount; i++) {
            DepartmentSeed seed = SeedCatalog.DEPARTMENTS.get(i);
            departments.add(new Department(
                    "DEP-%03d".formatted(i + 1),
                    seed.name(),
                    seed.location(),
                    "CC-%04d".formatted(1001 + i),
                    null));
        }
        return departments;
    }

    // ------------------------------------------------------------------
    // Step 2 — users, distributed across departments by weight
    // ------------------------------------------------------------------

    /**
     * Splits {@code userCount} across departments in proportion to their catalog weights.
     *
     * <p>Uniform department sizes are the clearest sign of synthetic data, so this produces a
     * realistic long tail: the largest department ends up roughly ten times the smallest. Every
     * department is guaranteed at least one member, which is what makes the manager back-fill and
     * the {@code employeeCount > 0} invariant safe.
     */
    private int[] apportionHeadcount(int deptCount, int userCount) {
        int totalWeight = SeedCatalog.totalWeight(deptCount);
        int[] counts = new int[deptCount];
        int assigned = 0;

        for (int i = 0; i < deptCount; i++) {
            int weight = SeedCatalog.DEPARTMENTS.get(i).weight();
            counts[i] = Math.max(1, (int) ((long) userCount * weight / totalWeight));
            assigned += counts[i];
        }

        // Hand out (or claw back) the rounding remainder so the total matches exactly.
        int remainder = userCount - assigned;
        for (int i = 0; remainder > 0; i++, remainder--) {
            counts[i % deptCount]++;
        }
        for (int i = 0; remainder < 0; i++) {
            int idx = i % deptCount;
            if (counts[idx] > 1) {
                counts[idx]--;
                remainder++;
            }
        }
        return counts;
    }

    /** A department assignment waiting for a user to be generated into it. */
    private record Slot(Department department, List<String> roles) {}

    /**
     * Creates the users, interleaved across departments.
     *
     * <p>The obvious implementation — loop the departments, generate each one's people — produces
     * ids in department blocks: {@code USR-0001} through {@code USR-0143} would all be Engineering.
     * The data would be correct, but the first page of the Users report would show a single
     * department repeated 50 times, and the column would look hard-coded rather than real.
     *
     * <p>So the assignments are built first, shuffled, and only then turned into users. Ids stay
     * strictly sequential while departments vary from the first row. The shuffle draws from the
     * same seeded {@link Random}, so the result is still reproducible.
     */
    private List<User> buildUsers(List<Department> departments,
                                  int[] headcount,
                                  Map<String, List<User>> usersByDepartment) {
        List<Slot> slots = new ArrayList<>();
        for (int d = 0; d < departments.size(); d++) {
            Slot slot = new Slot(departments.get(d), SeedCatalog.DEPARTMENTS.get(d).roles());
            for (int n = 0; n < headcount[d]; n++) {
                slots.add(slot);
            }
            usersByDepartment.put(departments.get(d).departmentId(), new ArrayList<>(headcount[d]));
        }
        Collections.shuffle(slots, random);

        List<User> users = new ArrayList<>(slots.size());
        Set<String> usedEmails = new HashSet<>();
        LocalDate today = LocalDate.now(clock);
        int sequence = 1;

        for (Slot slot : slots) {
            String first = pick(SeedCatalog.FIRST_NAMES);
            String last = pick(SeedCatalog.LAST_NAMES);
            UserStatus status = randomUserStatus();

            User user = new User(
                    "USR-%04d".formatted(sequence++),
                    first + " " + last,
                    uniqueEmail(first, last, usedEmails),
                    pick(slot.roles()),
                    status,
                    randomCreatedDate(today, status),
                    slot.department().departmentId());

            users.add(user);
            usersByDepartment.get(slot.department().departmentId()).add(user);
        }
        return users;
    }

    private UserStatus randomUserStatus() {
        int roll = random.nextInt(100);
        if (roll < 82) {
            return UserStatus.ACTIVE;
        }
        if (roll < 90) {
            return UserStatus.INACTIVE;
        }
        if (roll < 96) {
            return UserStatus.ON_LEAVE;
        }
        return UserStatus.PENDING;
    }

    /** Pending hires have not started yet, so their records are recent by definition. */
    private LocalDate randomCreatedDate(LocalDate today, UserStatus status) {
        return status == UserStatus.PENDING
                ? today.minusDays(random.nextInt(60))
                : today.minusDays(random.nextInt(MAX_TENURE_DAYS));
    }

    private String uniqueEmail(String first, String last, Set<String> used) {
        String base = (first + "." + last).toLowerCase(Locale.ROOT);
        String candidate = base + "@example.com";
        int suffix = 2;
        while (!used.add(candidate)) {
            candidate = base + suffix++ + "@example.com";
        }
        return candidate;
    }

    // ------------------------------------------------------------------
    // Step 3 — back-fill managers, resolving the circular foreign key
    // ------------------------------------------------------------------

    private List<Department> assignManagers(List<Department> departments,
                                            Map<String, List<User>> usersByDepartment) {
        List<Department> withManagers = new ArrayList<>(departments.size());
        for (Department department : departments) {
            List<User> candidates = usersByDepartment.get(department.departmentId());
            withManagers.add(department.withManagerId(chooseManager(candidates).userId()));
        }
        return withManagers;
    }

    /** Prefers an active employee whose job title suggests seniority, falling back progressively. */
    private User chooseManager(List<User> candidates) {
        List<User> senior = candidates.stream()
                .filter(u -> u.status() == UserStatus.ACTIVE)
                .filter(u -> SeedCatalog.MANAGERIAL_TITLE_MARKERS.stream().anyMatch(u.role()::contains))
                .toList();
        if (!senior.isEmpty()) {
            return pick(senior);
        }
        List<User> active = candidates.stream()
                .filter(u -> u.status() == UserStatus.ACTIVE)
                .toList();
        return pick(active.isEmpty() ? candidates : active);
    }

    // ------------------------------------------------------------------
    // Step 4 — projects
    // ------------------------------------------------------------------

    private List<Project> buildProjects(int projectCount,
                                        List<Department> departments,
                                        int[] headcount,
                                        Map<String, List<User>> usersByDepartment) {
        List<Project> projects = new ArrayList<>(projectCount);
        Set<String> usedNames = new HashSet<>();
        LocalDate today = LocalDate.now(clock);

        for (int i = 0; i < projectCount; i++) {
            // Larger departments run proportionally more projects.
            Department leadDepartment = departments.get(weightedDepartmentIndex(headcount));
            List<User> departmentUsers = usersByDepartment.get(leadDepartment.departmentId());

            ProjectStatus status = randomProjectStatus();
            LocalDate startDate = randomStartDate(today, status);

            projects.add(new Project(
                    "PRJ-%04d".formatted(i + 1),
                    uniqueProjectName(usedNames),
                    status,
                    startDate,
                    status.isOpen() ? null : randomEndDate(startDate, today),
                    chooseProjectOwner(departmentUsers).userId(),
                    leadDepartment.departmentId()));
        }
        return projects;
    }

    /** Picks a department index with probability proportional to its headcount. */
    private int weightedDepartmentIndex(int[] headcount) {
        int total = 0;
        for (int count : headcount) {
            total += count;
        }
        int target = random.nextInt(total);
        int running = 0;
        for (int i = 0; i < headcount.length; i++) {
            running += headcount[i];
            if (target < running) {
                return i;
            }
        }
        return headcount.length - 1;
    }

    private ProjectStatus randomProjectStatus() {
        int roll = random.nextInt(100);
        if (roll < 12) {
            return ProjectStatus.PLANNING;
        }
        if (roll < 52) {
            return ProjectStatus.ACTIVE;
        }
        if (roll < 62) {
            return ProjectStatus.ON_HOLD;
        }
        if (roll < 92) {
            return ProjectStatus.COMPLETED;
        }
        return ProjectStatus.CANCELLED;
    }

    /** Planned work may start in the future; everything else has already begun. */
    private LocalDate randomStartDate(LocalDate today, ProjectStatus status) {
        if (status == ProjectStatus.PLANNING) {
            return today.plusDays(random.nextInt(90));
        }
        if (status.isOpen()) {
            return today.minusDays(random.nextInt(MAX_TENURE_DAYS));
        }
        // Closed projects need enough elapsed time for a believable duration.
        return today.minusDays(MIN_CLOSED_PROJECT_AGE_DAYS
                + random.nextInt(MAX_TENURE_DAYS - MIN_CLOSED_PROJECT_AGE_DAYS));
    }

    /** Never in the future, and never before the start date. */
    private LocalDate randomEndDate(LocalDate startDate, LocalDate today) {
        LocalDate candidate = startDate.plusDays(30L + random.nextInt(470));
        return candidate.isAfter(today) ? today : candidate;
    }

    private User chooseProjectOwner(List<User> departmentUsers) {
        List<User> active = departmentUsers.stream()
                .filter(u -> u.status() == UserStatus.ACTIVE)
                .toList();
        return pick(active.isEmpty() ? departmentUsers : active);
    }

    private String uniqueProjectName(Set<String> used) {
        for (int attempt = 0; attempt < 50; attempt++) {
            String candidate = pick(SeedCatalog.PROJECT_CODENAMES) + " " + pick(SeedCatalog.PROJECT_NOUNS);
            if (used.add(candidate)) {
                return candidate;
            }
        }
        // Vocabulary exhausted for this run; fall back to a numbered variant.
        String base = pick(SeedCatalog.PROJECT_CODENAMES) + " " + pick(SeedCatalog.PROJECT_NOUNS);
        int suffix = 2;
        String candidate = base + " " + suffix;
        while (!used.add(candidate)) {
            candidate = base + " " + (++suffix);
        }
        return candidate;
    }

    // ------------------------------------------------------------------
    // Step 5 — staffing (the many-to-many)
    // ------------------------------------------------------------------

    private List<ProjectMember> buildProjectMembers(List<Project> projects,
                                                    List<User> allUsers,
                                                    Map<String, List<User>> usersByDepartment) {
        List<ProjectMember> members = new ArrayList<>();

        for (Project project : projects) {
            List<User> departmentUsers = usersByDepartment.get(project.departmentId());
            Set<String> staffed = new LinkedHashSet<>();

            // The owner is always on the team, and is always the LEAD.
            staffed.add(project.ownerId());
            members.add(new ProjectMember(
                    project.projectId(), project.ownerId(), ProjectRole.LEAD, 40 + random.nextInt(41)));

            int teamSize = 3 + random.nextInt(10);
            int attempts = 0;
            while (staffed.size() < teamSize && attempts++ < teamSize * 10) {
                // Mostly the lead department, but ~30% from elsewhere so that a project's
                // "departments involved" is genuinely greater than one.
                User candidate = random.nextInt(100) < 70
                        ? pick(departmentUsers)
                        : pick(allUsers);
                if (!staffed.add(candidate.userId())) {
                    continue;
                }
                boolean reviewer = random.nextInt(100) < 20;
                members.add(new ProjectMember(
                        project.projectId(),
                        candidate.userId(),
                        reviewer ? ProjectRole.REVIEWER : ProjectRole.CONTRIBUTOR,
                        reviewer ? 5 + random.nextInt(16) : 10 + random.nextInt(51)));
            }
        }
        return members;
    }

    // ------------------------------------------------------------------
    // Validation
    // ------------------------------------------------------------------

    private void validateRequest(int deptCount, int userCount, int projectCount) {
        if (deptCount < 1) {
            throw new IllegalArgumentException("departmentCount must be at least 1");
        }
        if (userCount < deptCount) {
            throw new IllegalArgumentException(
                    "userCount (%d) must be at least departmentCount (%d) so every department has a member"
                            .formatted(userCount, deptCount));
        }
        if (projectCount < 0) {
            throw new IllegalArgumentException("projectCount must not be negative");
        }
    }

    /**
     * Asserts every invariant the design document promises.
     *
     * <p>A violation means this generator has a bug, so it fails startup loudly rather than
     * serving subtly wrong data — a report that quietly disagrees with itself is worse than one
     * that refuses to load.
     */
    private void validate(SeedData data) {
        Map<String, Department> departmentsById = new HashMap<>();
        data.departments().forEach(d -> departmentsById.put(d.departmentId(), d));

        Map<String, User> usersById = new HashMap<>();
        data.users().forEach(u -> usersById.put(u.userId(), u));

        Map<String, Integer> headcountByDepartment = new HashMap<>();
        for (User user : data.users()) {
            check(departmentsById.containsKey(user.departmentId()),
                    "user %s references unknown department %s", user.userId(), user.departmentId());
            headcountByDepartment.merge(user.departmentId(), 1, Integer::sum);
        }

        check(new HashSet<>(data.users().stream().map(User::email).toList()).size() == data.users().size(),
                "duplicate email addresses generated");

        int summedHeadcount = headcountByDepartment.values().stream().mapToInt(Integer::intValue).sum();
        check(summedHeadcount == data.users().size(),
                "employee counts sum to %d but there are %d users", summedHeadcount, data.users().size());

        for (Department department : data.departments()) {
            check(headcountByDepartment.getOrDefault(department.departmentId(), 0) > 0,
                    "department %s has no members", department.departmentId());
            check(department.managerId() != null && usersById.containsKey(department.managerId()),
                    "department %s has an unresolvable manager %s",
                    department.departmentId(), department.managerId());
        }

        Set<String> memberKeys = new HashSet<>();
        Map<String, Set<String>> leadsByProject = new HashMap<>();
        for (ProjectMember member : data.projectMembers()) {
            check(memberKeys.add(member.projectId() + "|" + member.userId()),
                    "duplicate membership %s on %s", member.userId(), member.projectId());
            check(usersById.containsKey(member.userId()),
                    "membership references unknown user %s", member.userId());
            if (member.projectRole() == ProjectRole.LEAD) {
                leadsByProject.computeIfAbsent(member.projectId(), k -> new HashSet<>())
                        .add(member.userId());
            }
        }

        for (Project project : data.projects()) {
            check(usersById.containsKey(project.ownerId()),
                    "project %s references unknown owner %s", project.projectId(), project.ownerId());
            check(departmentsById.containsKey(project.departmentId()),
                    "project %s references unknown department %s",
                    project.projectId(), project.departmentId());
            check(project.status().isOpen() == (project.endDate() == null),
                    "project %s has status %s but endDate %s",
                    project.projectId(), project.status(), project.endDate());

            Set<String> leads = leadsByProject.getOrDefault(project.projectId(), Set.of());
            check(leads.equals(Set.of(project.ownerId())),
                    "project %s should have exactly its owner %s as LEAD but had %s",
                    project.projectId(), project.ownerId(), leads);
        }
    }

    private void check(boolean condition, String message, Object... args) {
        if (!condition) {
            throw new IllegalStateException("Seed data invariant violated: " + message.formatted(args));
        }
    }

    // ------------------------------------------------------------------

    private <T> T pick(List<T> options) {
        return options.get(random.nextInt(options.size()));
    }
}
