package net.ravik_cms.ravik_backend.users;

import net.ravik_cms.ravik_backend.attendance.AttendanceService;
import net.ravik_cms.ravik_backend.client.ClientRepository;
import net.ravik_cms.ravik_backend.dailyLog.DailyLogService;
import net.ravik_cms.ravik_backend.jobTitles.JobTitlesRepository;
import net.ravik_cms.ravik_backend.memberships.ProjectMembershipRepository;
import net.ravik_cms.ravik_backend.memberships.ProjectMembershipService;
import net.ravik_cms.ravik_backend.projects.entity.Projects;
import net.ravik_cms.ravik_backend.projects.repository.ProjectsRepository;
import net.ravik_cms.ravik_backend.roles.Roles;
import net.ravik_cms.ravik_backend.roles.RolesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class UserServiceEmailVerificationTest {
    private final UserRepository userRepository = mock(UserRepository.class);
    private final RolesRepository rolesRepository = mock(RolesRepository.class);
    private final ProjectsRepository projectsRepository = mock(ProjectsRepository.class);
    private final UserService userService = new UserService(userRepository, Mappers.getMapper(UserMapper.class),
            rolesRepository, projectsRepository, mock(ProjectMembershipRepository.class),
            mock(ProjectMembershipService.class), mock(DailyLogService.class), mock(ClientRepository.class),
            mock(AttendanceService.class), mock(JobTitlesRepository.class));

    @BeforeEach
    void setUp() {
        when(userRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private Users savedUser() {
        ArgumentCaptor<Users> saved = ArgumentCaptor.forClass(Users.class);
        verify(userRepository).save(saved.capture());
        return saved.getValue();
    }

    private static CreateClientDto client() {
        return new CreateClientDto("new", "new@ravik.local", "Password123!", "+254712345678", null, null);
    }

    @Test
    void selfRegisteredUserMustVerify() {
        userService.registerClient(client());
        assertTrue(savedUser().isEmailVerificationPending());
    }

    @Test
    void directlyAddedClientNeedsNoVerification() {
        userService.addClient(client());
        assertFalse(savedUser().isEmailVerificationPending());
    }

    @Test
    void staffWithSystemAccessNeedNoVerification() {
        UUID projectId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        when(projectsRepository.findById(projectId)).thenReturn(Optional.of(new Projects()));
        when(rolesRepository.findById(roleId)).thenReturn(Optional.of(new Roles()));
        CreateUserDto staff = new CreateUserDto();
        staff.setUserName("staff");
        staff.setEmail("staff@ravik.local");
        staff.setPassword("Password123!");
        staff.setHasSystemAccess(true);
        staff.setRoleId(roleId);

        userService.addUser(projectId, staff);

        assertFalse(savedUser().isEmailVerificationPending());
    }
}
