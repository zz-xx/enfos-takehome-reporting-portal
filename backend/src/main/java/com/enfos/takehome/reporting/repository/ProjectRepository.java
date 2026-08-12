package com.enfos.takehome.reporting.repository;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.domain.Project;
import com.enfos.takehome.reporting.domain.ProjectStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read access to {@link Project} records.
 *
 * <p>See {@link DepartmentRepository} for the rationale behind the repository layer and the
 * construction-time indexes.
 */
@Repository
public class ProjectRepository {

    private final List<Project> projects;
    private final Map<String, Project> byId;
    private final Map<String, Integer> countByDepartmentId;
    private final Map<ProjectStatus, Integer> countByStatus;

    public ProjectRepository(SeedData seedData) {
        this.projects = seedData.projects();
        this.byId = projects.stream()
                .collect(Collectors.toUnmodifiableMap(Project::projectId, Function.identity()));
        this.countByDepartmentId = projects.stream().collect(Collectors.collectingAndThen(
                Collectors.groupingBy(Project::departmentId, Collectors.summingInt(p -> 1)),
                Map::copyOf));
        this.countByStatus = projects.stream().collect(Collectors.collectingAndThen(
                Collectors.groupingBy(Project::status, Collectors.summingInt(p -> 1)),
                Map::copyOf));
    }

    /**
     * @return every project, in stable id order
     */
    public List<Project> findAll() {
        return projects;
    }

    /**
     * @param projectId the id to resolve
     * @return the matching project, or empty if the id is unknown
     */
    public Optional<Project> findById(String projectId) {
        return Optional.ofNullable(byId.get(projectId));
    }

    /**
     * Number of projects led by the given department.
     *
     * @param departmentId the lead department to count for
     * @return the project count, or zero for an unknown department
     */
    public int countByDepartmentId(String departmentId) {
        return countByDepartmentId.getOrDefault(departmentId, 0);
    }

    /**
     * Number of projects in a given lifecycle status.
     *
     * @param status the status to count
     * @return how many projects hold it, possibly zero
     */
    public int countByStatus(ProjectStatus status) {
        return countByStatus.getOrDefault(status, 0);
    }

    /**
     * @return the total number of projects
     */
    public int count() {
        return projects.size();
    }
}
