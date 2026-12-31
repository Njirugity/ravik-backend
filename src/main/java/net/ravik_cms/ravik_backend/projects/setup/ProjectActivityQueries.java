package net.ravik_cms.ravik_backend.projects.setup;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Cheap "has this project started using feature X?" checks, used by the setup guide and the
 * management-mode backfill. Kept in one place so feature repositories don't each grow an
 * {@code exists} method for this alone.
 */
@Component
@RequiredArgsConstructor
public class ProjectActivityQueries {
    private final EntityManager em;

    public boolean hasJobTitles(UUID projectId)  { return any("SELECT 1 FROM JobTitles x WHERE x.project.id = :p", projectId); }
    /** Default SYSTEM roles are seeded with every project, so only a CUSTOM role means the user made one. */
    public boolean hasCustomRole(UUID projectId) {
        return any("SELECT 1 FROM Roles x WHERE x.project.id = :p AND x.roleType = net.ravik_cms.ravik_backend.common.enums.RoleType.CUSTOM", projectId);
    }
    public boolean hasBudget(UUID projectId)       { return any("SELECT 1 FROM Budget x WHERE x.projects.id = :p", projectId); }
    public boolean hasCalendar(UUID projectId)     { return any("SELECT 1 FROM Calendar x WHERE x.project.id = :p", projectId); }
    public boolean hasMaterials(UUID projectId)    { return any("SELECT 1 FROM MaterialList x WHERE x.project.id = :p", projectId); }
    public boolean hasAttendance(UUID projectId)   { return any("SELECT 1 FROM Attendance x WHERE x.membership.project.id = :p", projectId); }
    public boolean hasExpenses(UUID projectId)     { return any("SELECT 1 FROM Expenses x WHERE x.project.id = :p", projectId); }
    public boolean hasPayments(UUID projectId)     { return any("SELECT 1 FROM Payment x WHERE x.project.id = :p", projectId); }
    public boolean hasPhases(UUID projectId)       { return any("SELECT 1 FROM Phases x WHERE x.project.id = :p", projectId); }
    public boolean hasMilestones(UUID projectId)   { return any("SELECT 1 FROM Milestones x WHERE x.project.id = :p", projectId); }
    public boolean hasDependencies(UUID projectId) { return any("SELECT 1 FROM MilestoneDependency x WHERE x.project.id = :p", projectId); }
    public boolean hasStartedMilestone(UUID projectId) {
        return any("SELECT 1 FROM Milestones x WHERE x.project.id = :p AND x.actualStartDate IS NOT NULL", projectId);
    }

    public long memberCount(UUID projectId) {
        return em.createQuery("SELECT COUNT(x) FROM ProjectMembership x WHERE x.project.id = :p", Long.class)
                .setParameter("p", projectId)
                .getSingleResult();
    }

    private boolean any(String jpql, UUID projectId) {
        return !em.createQuery(jpql)
                .setParameter("p", projectId)
                .setMaxResults(1)
                .getResultList()
                .isEmpty();
    }
}
