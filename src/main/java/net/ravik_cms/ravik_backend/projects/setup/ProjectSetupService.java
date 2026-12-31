package net.ravik_cms.ravik_backend.projects.setup;

import lombok.RequiredArgsConstructor;
import net.ravik_cms.ravik_backend.common.exception.ResourceNotFoundException;
import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Builds the getting-started checklist for a project. Each step is derived from the project's
 * data every time, so the guide can never disagree with what the user has actually done.
 * The mode chooses which steps are suggested, never which features may be used.
 */
@Service
@RequiredArgsConstructor
public class ProjectSetupService {
    private final ProjectsRepository projectsRepository;
    private final ProjectActivityQueries q;

    public SetupProgressDto getProgress(UUID projectId) {
        Projects project = projectsRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project not found"));
        ManagementMode mode = project.getManagementMode() != null ? project.getManagementMode() : ManagementMode.BASIC;

        List<SetupStepDto> steps = new ArrayList<>();
        // Job titles and roles come first: staff are added with both.
        steps.add(new SetupStepDto("jobTitles", q.hasJobTitles(projectId), true));
        // Optional: the default roles (Owner, Director, Accountant, Admin) already work.
        steps.add(new SetupStepDto("roles", q.hasCustomRole(projectId), false));
        steps.add(new SetupStepDto("team", q.memberCount(projectId) > 1, true));
        steps.add(new SetupStepDto("budget", q.hasBudget(projectId), true));
        if (mode == ManagementMode.ADVANCED) {
            steps.add(new SetupStepDto("calendar", q.hasCalendar(projectId), true));
            steps.add(new SetupStepDto("phases", q.hasPhases(projectId), true));
            steps.add(new SetupStepDto("milestones", q.hasMilestones(projectId), true));
            steps.add(new SetupStepDto("dependencies", q.hasDependencies(projectId), false));
            steps.add(new SetupStepDto("schedule", project.isScheduled(), true));
            steps.add(new SetupStepDto("progress", q.hasStartedMilestone(projectId), false));
        } else {
            steps.add(new SetupStepDto("materials", q.hasMaterials(projectId), true));
            steps.add(new SetupStepDto("attendance", q.hasAttendance(projectId), true));
            steps.add(new SetupStepDto("expense", q.hasExpenses(projectId), true));
            steps.add(new SetupStepDto("payment", q.hasPayments(projectId), false));
            steps.add(new SetupStepDto("calendar", q.hasCalendar(projectId), false));
        }
        return new SetupProgressDto(mode, project.isSetupGuideDismissed(), steps);
    }
}
