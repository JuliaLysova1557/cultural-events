package ru.fa.culturalevents.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.RoleRepository;
import ru.fa.culturalevents.repository.UserRepository;

class AdminUserServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private AdminUserService service;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        service = new AdminUserService(userRepository, roleRepository);
    }

    @Test
    void preventsAdministratorFromDisablingSelf() {
        User admin = mock(User.class);
        when(userRepository.findWithRoleById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service.update(
                1L, 1L, new UpdateUserRequest(RoleCode.ADMIN, false)
        ))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("CANNOT_RESTRICT_SELF"));

        verify(roleRepository, never()).findByCode(RoleCode.ADMIN);
    }

    @Test
    void changesAnotherUsersRoleAndState() {
        User user = mock(User.class);
        Role organizerRole = mock(Role.class);
        when(organizerRole.getCode()).thenReturn(RoleCode.ORGANIZER);
        when(user.getRole()).thenReturn(organizerRole);
        when(userRepository.findWithRoleById(2L)).thenReturn(Optional.of(user));
        when(roleRepository.findByCode(RoleCode.ORGANIZER)).thenReturn(Optional.of(organizerRole));

        var result = service.update(1L, 2L, new UpdateUserRequest(RoleCode.ORGANIZER, true));

        verify(user).setRole(organizerRole);
        verify(user).setEnabled(true);
        assertThat(result.role()).isEqualTo(RoleCode.ORGANIZER);
    }
}
