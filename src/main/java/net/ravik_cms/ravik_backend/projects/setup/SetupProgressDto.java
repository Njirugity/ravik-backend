package net.ravik_cms.ravik_backend.projects.setup;

import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;

import java.util.List;

public record SetupProgressDto(ManagementMode mode, boolean dismissed, List<SetupStepDto> steps) {}
