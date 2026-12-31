package net.ravik_cms.ravik_backend.common.dataInitializer;

import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.projects.setup.ProjectActivityQueries;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ManagementModeBackfillTest {

    private ProjectsRepository repo;
    private ProjectActivityQueries queries;
    private ManagementModeBackfill backfill;

    @BeforeEach
    void setUp() {
        repo = mock(ProjectsRepository.class);
        queries = mock(ProjectActivityQueries.class);
        backfill = new ManagementModeBackfill(repo, queries);
    }

    private Projects project() {
        Projects p = new Projects();
        p.setId(UUID.randomUUID());
        return p;
    }

    @Test
    void scheduledProjectBecomesAdvanced() {
        Projects p = project();
        p.setScheduled(true);
        assertEquals(ManagementMode.ADVANCED, backfill.infer(p));
    }

    @Test
    void projectWithPhasesBecomesAdvanced() {
        Projects p = project();
        when(queries.hasPhases(p.getId())).thenReturn(true);
        assertEquals(ManagementMode.ADVANCED, backfill.infer(p));
    }

    @Test
    void projectWithMilestonesBecomesAdvanced() {
        Projects p = project();
        when(queries.hasMilestones(p.getId())).thenReturn(true);
        assertEquals(ManagementMode.ADVANCED, backfill.infer(p));
    }

    @Test
    void projectWithNoPlanningDataBecomesBasic() {
        assertEquals(ManagementMode.BASIC, backfill.infer(project()));
    }

    @Test
    void onlyProjectsWithoutAModeAreUpdated() {
        Projects unset = project();
        when(repo.findAllByManagementModeIsNull()).thenReturn(List.of(unset));

        backfill.run();

        assertEquals(ManagementMode.BASIC, unset.getManagementMode());
        verify(repo).saveAll(List.of(unset));
    }

    @Test
    void doesNothingWhenEveryProjectHasAMode() {
        when(repo.findAllByManagementModeIsNull()).thenReturn(List.of());
        backfill.run();
        verify(repo, never()).saveAll(any());
    }
}
