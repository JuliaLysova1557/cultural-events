package ru.fa.culturalevents.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.RoleRepository;
import ru.fa.culturalevents.repository.UserRepository;

class AuthServiceTest {

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private PasswordEncoder passwordEncoder;
    private JwtTokenService jwtTokenService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        jwtTokenService = mock(JwtTokenService.class);
        authService = new AuthService(userRepository, roleRepository, passwordEncoder, jwtTokenService);
    }

    @Test
    void registersNormalizedUserWithSafeDefaultRole() {
        Role role = role(RoleCode.USER);
        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(false);
        when(roleRepository.findByCode(RoleCode.USER)).thenReturn(Optional.of(role));
        when(passwordEncoder.encode("Strong123")).thenReturn("bcrypt-hash");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtTokenService.issue(any(User.class)))
                .thenReturn(new JwtTokenService.IssuedToken("jwt", 3600));

        AuthResponse response = authService.register(new RegisterRequest(
                "  User@Example.COM ",
                "Strong123",
                "  Иван   Иванов  "
        ));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertThat(saved.getEmail()).isEqualTo("user@example.com");
        assertThat(saved.getFullName()).isEqualTo("Иван Иванов");
        assertThat(saved.getPasswordHash()).isEqualTo("bcrypt-hash");
        assertThat(saved.getRole().getCode()).isEqualTo(RoleCode.USER);
        assertThat(response.accessToken()).isEqualTo("jwt");
    }

    @Test
    void rejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("user@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest(
                "user@example.com",
                "Strong123",
                "Иван Иванов"
        )))
                .isInstanceOfSatisfying(ServiceException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
                    assertThat(exception.getCode()).isEqualTo("EMAIL_ALREADY_REGISTERED");
                });

        verify(userRepository, never()).save(any());
    }

    @Test
    void logsInWithCorrectPassword() {
        User user = user(RoleCode.ORGANIZER, true);
        when(userRepository.findByEmailIgnoreCase("organizer@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("Strong123", "stored-hash")).thenReturn(true);
        when(jwtTokenService.issue(user)).thenReturn(new JwtTokenService.IssuedToken("jwt", 3600));

        AuthResponse response = authService.login(new LoginRequest(
                "ORGANIZER@example.com",
                "Strong123"
        ));

        assertThat(response.user().role()).isEqualTo(RoleCode.ORGANIZER);
        assertThat(response.tokenType()).isEqualTo("Bearer");
    }

    @Test
    void hidesWhetherEmailOrPasswordWasIncorrect() {
        when(userRepository.findByEmailIgnoreCase("unknown@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest(
                "unknown@example.com",
                "wrong-password"
        )))
                .isInstanceOfSatisfying(ServiceException.class, exception -> {
                    assertThat(exception.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(exception.getCode()).isEqualTo("INVALID_CREDENTIALS");
                });
    }

    @Test
    void rejectsDisabledUserEvenWithCorrectPassword() {
        User user = user(RoleCode.USER, false);
        when(userRepository.findByEmailIgnoreCase("organizer@example.com"))
                .thenReturn(Optional.of(user));

        assertThatThrownBy(() -> authService.login(new LoginRequest(
                "organizer@example.com",
                "Strong123"
        ))).isInstanceOf(ServiceException.class);

        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtTokenService, never()).issue(any());
    }

    private static User user(RoleCode code, boolean enabled) {
        User user = new User();
        user.setEmail("organizer@example.com");
        user.setFullName("Организатор");
        user.setPasswordHash("stored-hash");
        user.setRole(role(code));
        user.setEnabled(enabled);
        return user;
    }

    private static Role role(RoleCode code) {
        Role role = new Role();
        role.setCode(code);
        role.setName(code.name());
        return role;
    }
}
