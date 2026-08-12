package com.enfos.takehome.reporting.repository;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.domain.User;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Read access to {@link User} records.
 *
 * <p>See {@link DepartmentRepository} for the rationale behind the repository layer and the
 * construction-time indexes.
 *
 * <p>{@link #countByDepartmentId(String)} is what backs the Departments report's required
 * "Employee Count" column. It is pre-aggregated here rather than scanned per row: without the
 * index, rendering all 18 departments would be 18 full passes over 750 users. With it, each row is
 * a map lookup.
 */
@Repository
public class UserRepository {

    private final List<User> users;
    private final Map<String, User> byId;
    private final Map<String, Integer> countByDepartmentId;

    public UserRepository(SeedData seedData) {
        this.users = seedData.users();
        this.byId = users.stream()
                .collect(Collectors.toUnmodifiableMap(User::userId, Function.identity()));
        this.countByDepartmentId = users.stream().collect(Collectors.collectingAndThen(
                Collectors.groupingBy(User::departmentId, Collectors.summingInt(u -> 1)),
                Map::copyOf));
    }

    /**
     * @return every user, in stable id order
     */
    public List<User> findAll() {
        return users;
    }

    /**
     * @param userId the id to resolve
     * @return the matching user, or empty if the id is unknown
     */
    public Optional<User> findById(String userId) {
        return Optional.ofNullable(byId.get(userId));
    }

    /**
     * Resolves a user id to a display name, used for the "Manager" and "Owner" columns.
     *
     * @param userId the id to resolve, may be {@code null}
     * @return the user's name, or {@code "Unassigned"} if it cannot be resolved
     */
    public String nameById(String userId) {
        User user = userId == null ? null : byId.get(userId);
        return user == null ? "Unassigned" : user.name();
    }

    /**
     * Number of users whose home department is the given one.
     *
     * <p>This is a derived value, computed from the user data rather than stored on the department,
     * so the two can never disagree.
     *
     * @param departmentId the department to count
     * @return the headcount, or zero for an unknown department
     */
    public int countByDepartmentId(String departmentId) {
        return countByDepartmentId.getOrDefault(departmentId, 0);
    }

    /**
     * @return the total number of users
     */
    public int count() {
        return users.size();
    }
}
