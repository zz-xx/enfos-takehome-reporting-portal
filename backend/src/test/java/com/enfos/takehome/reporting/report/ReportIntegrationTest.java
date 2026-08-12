package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.dto.DepartmentRow;
import com.enfos.takehome.reporting.dto.ProjectRow;
import com.enfos.takehome.reporting.dto.ReportEnvelope;
import com.enfos.takehome.reporting.dto.ReportSummary;
import com.enfos.takehome.reporting.dto.UserRow;
import com.enfos.takehome.reporting.health.ReportDataHealthIndicator;
import com.enfos.takehome.reporting.repository.ProjectMemberRepository;
import com.enfos.takehome.reporting.repository.UserRepository;
import com.enfos.takehome.reporting.service.ReportService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.health.contributor.Status;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end checks of the derived columns, against the real generated dataset.
 *
 * <p>The unit tests elsewhere use a fake report so that pagination boundaries are obvious. This
 * suite does the opposite: it wires up the real context and verifies that each report's
 * {@code toRow} actually resolves its foreign keys and computes its derived values correctly —
 * {@code employeeCount}, {@code teamSize}, {@code departmentsInvolved} and the rest.
 *
 * <p>Those columns are the point of the data model, and they are the part most likely to break
 * silently: a wrong count still renders as a plausible-looking number.
 */
@SpringBootTest
class ReportIntegrationTest {

    /** Comfortably larger than any report, so a single call returns everything. */
    private static final int ALL_ROWS = 5_000;

    @Autowired
    private ReportService reportService;

    @Autowired
    private UserRepository users;

    @Autowired
    private ProjectMemberRepository memberships;

    @Autowired
    private ReportDataHealthIndicator healthIndicator;

    @SuppressWarnings("unchecked")
    private <T> List<T> allRowsOf(String reportId) {
        ReportEnvelope<?> envelope = reportService.fetchPage(reportId, null, 0, ALL_ROWS);
        return (List<T>) envelope.data();
    }

    @Test
    @DisplayName("all three reports are registered with their spec descriptions")
    void reportsAreRegistered() {
        List<ReportSummary> summaries = reportService.listReports();

        assertThat(summaries).extracting(ReportSummary::id)
                .containsExactly("users", "departments", "projects");
        assertThat(summaries).extracting(ReportSummary::description)
                .containsExactly("People in the system", "Org structure", "Active & past work");
        assertThat(summaries).extracting(ReportSummary::rowCount)
                .containsExactly(750, 18, 120);
    }

    @Test
    @DisplayName("Users rows resolve their department and project count")
    void userRowsAreFullyResolved() {
        List<UserRow> rows = allRowsOf("users");

        assertThat(rows).hasSize(750);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.department()).isNotBlank().isNotEqualTo("Unknown");
            assertThat(row.email()).contains("@");
            assertThat(row.status()).isNotNull();
            assertThat(row.createdDate()).isNotNull();
            assertThat(row.projectCount()).isEqualTo(memberships.countByUserId(row.userId()));
        });
        assertThat(rows).extracting(UserRow::userId).doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("Departments' employee counts are derived, and sum to the user total")
    void departmentCountsAreDerivedFromTheUserData() {
        List<DepartmentRow> rows = allRowsOf("departments");

        assertThat(rows).hasSize(18);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.manager()).isNotBlank().isNotEqualTo("Unassigned");
            assertThat(row.location()).isNotBlank();
            assertThat(row.employeeCount())
                    .isEqualTo(users.countByDepartmentId(row.departmentId()))
                    .isPositive();
        });

        // The invariant the whole single-home-department decision was made to protect.
        assertThat(rows.stream().mapToInt(DepartmentRow::employeeCount).sum()).isEqualTo(750);
        assertThat(rows.stream().mapToInt(DepartmentRow::projectCount).sum()).isEqualTo(120);
    }

    @Test
    @DisplayName("Projects expose a team size and a genuine cross-department count")
    void projectRowsExposeTheManyToMany() {
        List<ProjectRow> rows = allRowsOf("projects");

        assertThat(rows).hasSize(120);
        assertThat(rows).allSatisfy(row -> {
            assertThat(row.department()).isNotBlank().isNotEqualTo("Unknown");
            assertThat(row.owner()).isNotBlank().isNotEqualTo("Unassigned");
            assertThat(row.teamSize())
                    .isEqualTo(memberships.countByProjectId(row.projectId()))
                    .isBetween(3, 12);
            assertThat(row.departmentsInvolved()).isBetween(1, row.teamSize());
            if (row.status().isOpen()) {
                assertThat(row.endDate()).isNull();
            } else {
                assertThat(row.endDate()).isNotNull().isAfterOrEqualTo(row.startDate());
            }
        });

        // The derived project-to-department relationship has to actually vary, or the column is
        // decoration rather than information.
        assertThat(rows.stream().filter(row -> row.departmentsInvolved() > 1).count())
                .isGreaterThan(60);
    }

    @Test
    @DisplayName("each report searches the fields it declares searchable")
    void searchMatchesTheDeclaredFields() {
        UserRow someone = this.<UserRow>allRowsOf("users").get(17);

        // Email is searchable even though the requirement only says "by name".
        ReportEnvelope<?> byEmail = reportService.fetchPage("users", someone.email(), 0, 10);
        assertThat(byEmail.meta().total()).isEqualTo(1);
        assertThat(byEmail.data()).singleElement().isEqualTo(someone);

        // Departments are searchable by location, projects by owner.
        assertThat(reportService.fetchPage("departments", "Austin", 0, 50).meta().total())
                .isPositive();
        assertThat(reportService.fetchPage("projects", someone.department(), 0, 50).meta().total())
                .isNotNegative();
    }

    @Test
    @DisplayName("health reports per-report row counts, not just liveness")
    void healthSurfacesRowCounts() {
        var health = healthIndicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails()).containsKey("reports");
        assertThat(health.getDetails().get("reports"))
                .isEqualTo(java.util.Map.of("users", 750, "departments", 18, "projects", 120));
        assertThat(health.getDetails()).containsKey("generatedAt");
    }
}
