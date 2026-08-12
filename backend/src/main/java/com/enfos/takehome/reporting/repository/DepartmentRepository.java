package com.enfos.takehome.reporting.repository;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.domain.Department;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read access to {@link Department} records.
 *
 * <p>This class is the seam a real database would plug into. Everything above it — reports,
 * service, controller — depends only on these method signatures, so migrating to JPA would mean
 * replacing this class with a {@code JpaRepository} interface and changing nothing else.
 *
 * <p>The id index is built once at construction rather than scanned per request. Spring beans are
 * singletons shared across all request threads, so the index must be immutable; it is wrapped
 * accordingly and never mutated after construction.
 */
@Repository
public class DepartmentRepository {

    private final List<Department> departments;
    private final Map<String, Department> byId;

    public DepartmentRepository(SeedData seedData) {
        this.departments = seedData.departments();
        this.byId = departments.stream()
                .collect(Collectors.toUnmodifiableMap(Department::departmentId, Function.identity()));
    }

    /**
     * @return every department, in stable display order
     */
    public List<Department> findAll() {
        return departments;
    }

    /**
     * @param departmentId the id to resolve
     * @return the matching department, or empty if the id is unknown
     */
    public Optional<Department> findById(String departmentId) {
        return Optional.ofNullable(byId.get(departmentId));
    }

    /**
     * Resolves a department id to its display name.
     *
     * @param departmentId the id to resolve, may be {@code null}
     * @return the department name, or {@code "Unknown"} if it cannot be resolved
     */
    public String nameById(String departmentId) {
        Department department = departmentId == null ? null : byId.get(departmentId);
        return department == null ? "Unknown" : department.name();
    }

    /**
     * @return the total number of departments
     */
    public int count() {
        return departments.size();
    }
}
