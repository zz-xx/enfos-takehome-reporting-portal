package com.enfos.takehome.reporting.repository;

import com.enfos.takehome.reporting.data.SeedData;
import com.enfos.takehome.reporting.domain.ProjectMember;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Read access to {@link ProjectMember} rows — the user-to-project many-to-many.
 *
 * <p>Indexed in both directions at construction, because both are needed: by project id for the
 * Projects report's team size and involved-departments columns, and by user id for the Users
 * report's project count.
 *
 * <p>This is where the in-memory model earns its keep. The equivalent JPA mapping would be a
 * {@code @ManyToMany} whose lazy collections produce an N+1 query per rendered page, and whose
 * standard fix ({@code JOIN FETCH}) does not combine cleanly with {@code LIMIT}/{@code OFFSET}.
 * Here both directions are pre-computed once and every lookup is O(1).
 */
@Repository
public class ProjectMemberRepository {

    private final List<ProjectMember> members;
    private final Map<String, List<ProjectMember>> byProjectId;
    private final Map<String, List<ProjectMember>> byUserId;

    public ProjectMemberRepository(SeedData seedData) {
        this.members = seedData.projectMembers();
        this.byProjectId = index(members, ProjectMember::projectId);
        this.byUserId = index(members, ProjectMember::userId);
    }

    private static Map<String, List<ProjectMember>> index(
            List<ProjectMember> rows,
            java.util.function.Function<ProjectMember, String> keyFn) {
        return rows.stream().collect(Collectors.collectingAndThen(
                Collectors.groupingBy(keyFn, Collectors.toUnmodifiableList()), Map::copyOf));
    }

    /**
     * @return every staffing row
     */
    public List<ProjectMember> findAll() {
        return members;
    }

    /**
     * @param projectId the project to look up
     * @return that project's team, or an empty list if it has none
     */
    public List<ProjectMember> findByProjectId(String projectId) {
        return byProjectId.getOrDefault(projectId, List.of());
    }

    /**
     * @param userId the user to look up
     * @return every project that user is staffed on, or an empty list
     */
    public List<ProjectMember> findByUserId(String userId) {
        return byUserId.getOrDefault(userId, List.of());
    }

    /**
     * @param projectId the project to count
     * @return how many people are staffed on it
     */
    public int countByProjectId(String projectId) {
        return findByProjectId(projectId).size();
    }

    /**
     * @param userId the user to count
     * @return how many projects that user is staffed on
     */
    public int countByUserId(String userId) {
        return findByUserId(userId).size();
    }

    /**
     * @return the total number of staffing rows
     */
    public int count() {
        return members.size();
    }
}
