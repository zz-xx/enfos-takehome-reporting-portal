package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.domain.Project;
import com.enfos.takehome.reporting.domain.ProjectMember;
import com.enfos.takehome.reporting.domain.ProjectStatus;
import com.enfos.takehome.reporting.domain.User;
import com.enfos.takehome.reporting.dto.ProjectRow;
import com.enfos.takehome.reporting.dto.ReportStat;
import com.enfos.takehome.reporting.dto.StatTone;
import com.enfos.takehome.reporting.repository.DepartmentRepository;
import com.enfos.takehome.reporting.repository.ProjectMemberRepository;
import com.enfos.takehome.reporting.repository.ProjectRepository;
import com.enfos.takehome.reporting.repository.UserRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The Projects report — "Active &amp; past work".
 *
 * <p>Reads from all four repositories, because a project row resolves references in three
 * directions: its lead department, its owner, and its team.
 */
@Component
@Order(3)
public class ProjectReport implements ReportDefinition<Project, ProjectRow> {

    private final ProjectRepository projects;
    private final DepartmentRepository departments;
    private final UserRepository users;
    private final ProjectMemberRepository memberships;

    public ProjectReport(ProjectRepository projects,
                         DepartmentRepository departments,
                         UserRepository users,
                         ProjectMemberRepository memberships) {
        this.projects = projects;
        this.departments = departments;
        this.users = users;
        this.memberships = memberships;
    }

    @Override
    public String id() {
        return "projects";
    }

    @Override
    public String name() {
        return "Projects";
    }

    @Override
    public String description() {
        return "Active & past work";
    }

    /**
     * Lifecycle breakdown, plus the one figure that only exists because of the join table: how much
     * work is staffed across more than one department.
     */
    @Override
    public List<ReportStat> stats() {
        long crossFunctional = projects.findAll().stream()
                .filter(project ->
                        countDistinctDepartments(memberships.findByProjectId(project.projectId())) > 1)
                .count();

        return List.of(
                ReportStat.of("Active", projects.countByStatus(ProjectStatus.ACTIVE), StatTone.GOOD),
                ReportStat.of("Completed", projects.countByStatus(ProjectStatus.COMPLETED), StatTone.NEUTRAL),
                ReportStat.of("Planning", projects.countByStatus(ProjectStatus.PLANNING), StatTone.INFO),
                ReportStat.of("On hold", projects.countByStatus(ProjectStatus.ON_HOLD), StatTone.WARNING),
                ReportStat.of("Cross-functional", crossFunctional, StatTone.INFO),
                // Total staffing rows — the size of the join table itself. Belongs to Projects
                // because it counts people assigned *to projects*, and it is the one figure that
                // describes the relationship rather than either entity.
                ReportStat.of("Assignments", memberships.count(), StatTone.NEUTRAL));
    }

    @Override
    public List<Project> rows() {
        return projects.findAll();
    }

    @Override
    public String searchableText(Project project) {
        return String.join(" ",
                project.projectId(),
                project.name(),
                departments.nameById(project.departmentId()),
                users.nameById(project.ownerId()));
    }

    @Override
    public ProjectRow toRow(Project project) {
        List<ProjectMember> team = memberships.findByProjectId(project.projectId());
        return new ProjectRow(
                project.projectId(),
                project.name(),
                departments.nameById(project.departmentId()),
                users.nameById(project.ownerId()),
                project.status(),
                project.startDate(),
                project.endDate(),
                team.size(),
                countDistinctDepartments(team));
    }

    /**
     * The derived project-to-department many-to-many.
     *
     * <p>A project formally belongs to one lead department, but its team is drawn from wherever the
     * right people are. Counting the distinct home departments of its members surfaces
     * cross-functional work without a stored join table — and, being derived, it cannot drift out
     * of step with the staffing data.
     *
     * @param team the project's staffing rows
     * @return how many distinct departments the team spans
     */
    private int countDistinctDepartments(List<ProjectMember> team) {
        return (int) team.stream()
                .map(member -> users.findById(member.userId()))
                .filter(java.util.Optional::isPresent)
                .map(java.util.Optional::get)
                .map(User::departmentId)
                .distinct()
                .count();
    }
}
