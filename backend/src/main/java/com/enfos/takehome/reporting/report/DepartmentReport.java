package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.domain.Department;
import com.enfos.takehome.reporting.dto.DepartmentRow;
import com.enfos.takehome.reporting.repository.DepartmentRepository;
import com.enfos.takehome.reporting.repository.ProjectRepository;
import com.enfos.takehome.reporting.repository.UserRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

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
