package net.ravik_cms.ravik_backend.projects.service;

import net.ravik_cms.ravik_backend.client.Client;
import net.ravik_cms.ravik_backend.common.dataInitializer.RolesSeeder;
import net.ravik_cms.ravik_backend.locations.service.LocationService;
import net.ravik_cms.ravik_backend.memberships.ProjectMembershipRepository;
import net.ravik_cms.ravik_backend.projects.dtos.ProjectDto;
import net.ravik_cms.ravik_backend.projects.entity.ManagementMode;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.mapper.ProjectMapper;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.projects.service.impl.ProjectServiceImpl;
import net.ravik_cms.ravik_backend.users.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ProjectServiceImplTest {

    private ProjectMapper mapper;
    private ProjectServiceImpl service;

    @BeforeEach
    void setUp() {
        mapper = mock(ProjectMapper.class);
        service = new ProjectServiceImpl(mock(ProjectsRepository.class), mapper, mock(UserRepository.class),
                mock(ProjectMembershipRepository.class), mock(RolesSeeder.class), mock(LocationService.class));
        when(mapper.toProjects(any())).thenAnswer(inv -> new Projects());
    }

    private ProjectDto dto(ManagementMode mode) {
        ProjectDto dto = new ProjectDto();
        dto.setTitle("Test");
        dto.setWardId(1L);
        dto.setManagementMode(mode);
        return dto;
    }

    @Test
    void createDefaultsToBasicWhenNoModeIsGiven() {
        Projects created = service.createProject(dto(null), new Client());
        assertEquals(ManagementMode.BASIC, created.getManagementMode());
    }

    @Test
    void createKeepsTheChosenMode() {
        Projects created = service.createProject(dto(ManagementMode.ADVANCED), new Client());
        assertEquals(ManagementMode.ADVANCED, created.getManagementMode());
    }
}
