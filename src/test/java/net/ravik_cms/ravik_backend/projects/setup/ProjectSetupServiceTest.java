package net.ravik_cms.ravik_backend.projects.setup;

import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProjectSetupServiceTest {

    private ProjectActivityQueries queries;
    private ProjectSetupService service;
    private final Projects project = new Projects();

    @BeforeEach
    void setUp() {
        ProjectsRepository repo = mock(ProjectsRepository.class);
        queries = mock(ProjectActivityQueries.class);
        service = new ProjectSetupService(repo, queries);
        project.setId(UUID.randomUUID());
        when(repo.findById(project.getId())).thenReturn(Optional.of(project));
    }

    private List<String> keys(SetupProgressDto dto) {
        return dto.steps().stream().map(SetupStepDto::key).toList();
    }

    private Map<String, Boolean> done(SetupProgressDto dto) {
        return dto.steps().stream().collect(Collectors.toMap(SetupStepDto::key, SetupStepDto::done));
    }

    @Test
    void basicModeSuggestsRecordKeepingNotScheduling() {
        project.setManagementMode(ManagementMode.BASIC);
        SetupProgressDto dto = service.getProgress(project.getId());

        assertEquals(ManagementMode.BASIC, dto.mode());
        assertEquals(List.of("jobTitles", "roles", "team", "budget", "materials", "attendance", "expense", "payment", "calendar"), keys(dto));
        assertFalse(keys(dto).contains("phases"));
    }

    @Test
    void advancedModeSuggestsThePlanningSequence() {
        project.setManagementMode(ManagementMode.ADVANCED);
        SetupProgressDto dto = service.getProgress(project.getId());

        assertEquals(List.of("jobTitles", "roles", "team", "budget", "calendar", "phases", "milestones", "dependencies", "schedule", "progress"), keys(dto));
    }

    @Test
    void missingModeIsTreatedAsBasic() {
        project.setManagementMode(null);
        assertEquals(ManagementMode.BASIC, service.getProgress(project.getId()).mode());
    }

    @Test
    void doneFlagsComeFromProjectData() {
        project.setManagementMode(ManagementMode.ADVANCED);
        project.setScheduled(true);
        when(queries.hasBudget(any())).thenReturn(true);
        when(queries.memberCount(any())).thenReturn(1L);   // only the owner
        when(queries.hasPhases(any())).thenReturn(true);
        when(queries.hasJobTitles(any())).thenReturn(true);

        Map<String, Boolean> done = done(service.getProgress(project.getId()));

        assertTrue(done.get("jobTitles"));
        assertFalse(done.get("roles"));
        assertTrue(done.get("budget"));
        assertFalse(done.get("team"));
        assertTrue(done.get("phases"));
        assertFalse(done.get("milestones"));
        assertTrue(done.get("schedule"));
    }

    @Test
    void reportsDismissal() {
        project.setSetupGuideDismissed(true);
        assertTrue(service.getProgress(project.getId()).dismissed());
    }
}
