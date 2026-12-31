package net.ravik_cms.ravik_backend.common.dataInitializer;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.projects.setup.ProjectActivityQueries;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Gives projects created before management modes existed a mode that matches how they are
 * already used: ADVANCED once they have a schedule, phases or milestones, BASIC otherwise.
 * Only touches rows with no mode, so it does nothing after the first run.
 */
@Slf4j
@Order(10)
@Component
@RequiredArgsConstructor
public class ManagementModeBackfill implements CommandLineRunner {
    private final ProjectsRepository projectsRepository;
    private final ProjectActivityQueries queries;

    @Override
    @Transactional
    public void run(String... args) {
        List<Projects> pending = projectsRepository.findAllByManagementModeIsNull();
        for (Projects project : pending) {
            project.setManagementMode(infer(project));
        }
        if (!pending.isEmpty()) {
            projectsRepository.saveAll(pending);
            log.info("Assigned a management mode to {} existing project(s)", pending.size());
        }
    }

    ManagementMode infer(Projects project) {
        boolean planned = project.isScheduled()
                || queries.hasPhases(project.getId())
                || queries.hasMilestones(project.getId());
        return planned ? ManagementMode.ADVANCED : ManagementMode.BASIC;
    }
}
