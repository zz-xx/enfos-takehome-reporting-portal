package com.enfos.takehome.reporting.report;

import com.enfos.takehome.reporting.domain.User;
import com.enfos.takehome.reporting.domain.UserStatus;
import com.enfos.takehome.reporting.dto.ReportStat;
import com.enfos.takehome.reporting.dto.StatTone;
import com.enfos.takehome.reporting.dto.UserRow;
import com.enfos.takehome.reporting.repository.DepartmentRepository;
import com.enfos.takehome.reporting.repository.ProjectMemberRepository;
import com.enfos.takehome.reporting.repository.UserRepository;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * The Users report — "People in the system".
 *
 * <p>{@code @Order} controls where this report appears on the landing page. Spring honours it when
 * injecting the collection of {@link ReportDefinition} beans, which keeps the report ordering
 * declarative instead of hard-coded in the service.
 */
@Component
@Order(1)
public class UserReport implements ReportDefinition<User, UserRow> {

    private final UserRepository users;
    private final DepartmentRepository departments;
    private final ProjectMemberRepository memberships;

    public UserReport(UserRepository users,
                      DepartmentRepository departments,
                      ProjectMemberRepository memberships) {
        this.users = users;
        this.departments = departments;
        this.memberships = memberships;
    }

    @Override
    public String id() {
        return "users";
    }

    @Override
    public String name() {
        return "Users";
    }

    @Override
    public String description() {
        return "People in the system";
    }

    /**
     * Employment status breakdown — a partition of the whole report, so the four figures sum to
     * the row count and the landing page can render them as a proportion.
     */
    @Override
    public List<ReportStat> stats() {
        return List.of(
                ReportStat.of("Active", users.countByStatus(UserStatus.ACTIVE), StatTone.GOOD),
                ReportStat.of("On leave", users.countByStatus(UserStatus.ON_LEAVE), StatTone.WARNING),
                ReportStat.of("Pending", users.countByStatus(UserStatus.PENDING), StatTone.INFO),
                ReportStat.of("Inactive", users.countByStatus(UserStatus.INACTIVE), StatTone.NEUTRAL));
    }

    @Override
    public List<User> rows() {
        return users.findAll();
    }

    @Override
    public String searchableText(User user) {
        return String.join(" ",
                user.userId(),
                user.name(),
                user.email(),
                user.role(),
                departments.nameById(user.departmentId()));
    }

    @Override
    public UserRow toRow(User user) {
        return new UserRow(
                user.userId(),
                user.name(),
                user.email(),
                user.role(),
                departments.nameById(user.departmentId()),
                user.status(),
                user.createdDate(),
                memberships.countByUserId(user.userId()));
    }
}
