package net.ravik_cms.ravik_backend.projects.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import net.ravik_cms.ravik_backend.authorization.RequirePermission;
import net.ravik_cms.ravik_backend.budget.dtos.CreateBudgetDto;
import net.ravik_cms.ravik_backend.projects.dtos.CreateProjectAndBudgetDto;
import net.ravik_cms.ravik_backend.projects.dtos.ProjectDto;
import net.ravik_cms.ravik_backend.projects.dtos.ProjectInfoDto;
import net.ravik_cms.ravik_backend.projects.dtos.ProjectPatchDto;
import net.ravik_cms.ravik_backend.projects.service.ProjectOrchestrationService;
import net.ravik_cms.ravik_backend.projects.service.ProjectService;
import net.ravik_cms.ravik_backend.projects.setup.ProjectSetupService;
import net.ravik_cms.ravik_backend.projects.setup.SetupProgressDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects")
@RequiredArgsConstructor
public class ProjectController {
    private final ProjectService projectService;
    private final ProjectOrchestrationService orchestrationService;
    private final ProjectSetupService projectSetupService;

    @PostMapping
    public ResponseEntity <ProjectInfoDto> createProject(@Valid @RequestBody CreateProjectAndBudgetDto request,
                                                         @AuthenticationPrincipal UserDetails currentUser){
        ProjectDto project = request.projectDto();
        List<CreateBudgetDto> budget = request.budgetDtoList();
        ProjectInfoDto body = orchestrationService.createProject(project, currentUser.getUsername(), budget);
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @RequirePermission("READ_PROJECT")
    @GetMapping("/{id}")
    public ResponseEntity<ProjectInfoDto> getProject(@PathVariable UUID id, @AuthenticationPrincipal UserDetails currentUser){
        ProjectInfoDto project = projectService.getProject(id, currentUser.getUsername());
        return ResponseEntity.ok(project);
    }
    /** Getting-started checklist for the project's management mode, derived from its data. */
    @RequirePermission("READ_PROJECT")
    @GetMapping("/{id}/setup-progress")
    public ResponseEntity<SetupProgressDto> getSetupProgress(@PathVariable UUID id,
                                                            @AuthenticationPrincipal UserDetails currentUser){
        // The permission above is checked against the X-Project-ID header; this confirms the
        // caller is also a member of the project in the path.
        projectService.getProject(id, currentUser.getUsername());
        return ResponseEntity.ok(projectSetupService.getProgress(id));
    }

    @GetMapping
    public ResponseEntity<List<ProjectInfoDto>> getAllProjects(@AuthenticationPrincipal UserDetails currentUser){
        List<ProjectInfoDto> projects = projectService.getAllProjects(currentUser.getUsername());
        return ResponseEntity.ok(projects);
    }

    @RequirePermission("UPDATE_PROJECT")
    @PutMapping("/{id}")
    public ResponseEntity<ProjectPatchDto> patchProject(@PathVariable UUID id, @RequestBody ProjectPatchDto request,
                                                        @AuthenticationPrincipal UserDetails currentUser){
        ProjectPatchDto patchedProject = projectService.patchProject(id, currentUser.getUsername(),request);
        return ResponseEntity.ok(patchedProject);
    }

    @RequirePermission("DELETE_PROJECT")
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProject(@PathVariable UUID id, @AuthenticationPrincipal UserDetails currentUser){
        projectService.deleteProject(id, currentUser.getUsername());
        return ResponseEntity.noContent().build();
    }
}
