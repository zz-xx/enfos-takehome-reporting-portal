package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.domain.Department;
import com.enfos.takehome.reporting.dto.DepartmentRow;
import com.enfos.takehome.reporting.dto.ReportStat;
import com.enfos.takehome.reporting.dto.StatTone;
import com.enfos.takehome.reporting.repository.DepartmentRepository;
import com.enfos.takehome.reporting.repository.ProjectRepository;
import com.enfos.takehome.reporting.repository.UserRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * The Departments report — "Org structure".
 *
 * <p>This is the one report whose rows depend on another report's data: both the required
 * "Employee Count" column and the added "Project Count" column are computed from the user and
 * project datasets at request time rather than stored on the department itself. Both repositories
 * pre-aggregate those counts at startup, so each row costs a map lookup rather than a scan.
 */
@Component
@Order(2)
public class DepartmentReport implements ReportDefinition<Department, DepartmentRow> {

    private final DepartmentRepository departments;
    private final UserRepository users;
    private final ProjectRepository projects;

    public DepartmentReport(DepartmentRepository departments,
                            UserRepository users,
                            ProjectRepository projects) {
        this.departments = departments;
        this.users = users;
        this.projects = projects;
    }

    @Override
    public String id() {
        return "departments";
    }

    @Override
    public String name() {
        return "Departments";
    }

    @Override
    public String description() {
        return "Org structure";
    }

    /**
     * Departments have no status dimension, so this report describes itself by shape instead —
     * geographic spread and the distribution of headcount.
     *
     * <p>This asymmetry is exactly why {@code stats()} returns a free-form list rather than a
     * fixed set of fields: a status breakdown would have been meaningless here.
     */
    @Override
    public List<ReportStat> stats() {
        List<Department> all = departments.findAll();
        if (all.isEmpty()) {
            return List.of();
        }

        long locations = all.stream().map(Department::location).distinct().count();

        int[] headcounts = all.stream()
                .mapToInt(department -> users.countByDepartmentId(department.departmentId()))
                .sorted()
                .toArray();
        int median = headcounts[headcounts.length / 2];

        Department largest = all.stream()
                .max(Comparator.comparingInt(d -> users.countByDepartmentId(d.departmentId())))
                .orElseThrow();

        return List.of(
                ReportStat.of("Locations", locations, StatTone.INFO),
                ReportStat.of("Median size", median, StatTone.NEUTRAL),
                new ReportStat("Largest",
                        "%s · %d".formatted(largest.name(), users.countByDepartmentId(largest.departmentId())),
                        StatTone.GOOD));
    }

    @Override
    public List<Department> rows() {
        return departments.findAll();
    }

    @Override
    public String searchableText(Department department) {
        return String.join(" ",
                department.departmentId(),
                department.name(),
                users.nameById(department.managerId()),
                department.location());
    }

    @Override
    public DepartmentRow toRow(Department department) {
        return new DepartmentRow(
                department.departmentId(),
                department.name(),
                users.nameById(department.managerId()),
                users.countByDepartmentId(department.departmentId()),
                department.location(),
                projects.countByDepartmentId(department.departmentId()));
    }
}
