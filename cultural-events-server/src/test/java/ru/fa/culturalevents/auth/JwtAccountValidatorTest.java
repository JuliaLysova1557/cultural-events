package ru.fa.culturalevents.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.UserRepository;

class JwtAccountValidatorTest {

    @Test
    void invalidatesTokenWhenRoleChanged() {
        UserRepository repository = mock(UserRepository.class);
        User user = mock(User.class);
        Role role = mock(Role.class);
        when(user.isEnabled()).thenReturn(true);
        when(user.getRole()).thenReturn(role);
        when(role.getCode()).thenReturn(RoleCode.USER);
        when(repository.findWithRoleById(5L)).thenReturn(Optional.of(user));
        Jwt token = new Jwt(
                "token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "HS256"), Map.of("uid", 5L, "role", "ORGANIZER", "sub", "user@example.com")
        );

        var result = new JwtAccountValidator(repository).validate(token);

        assertThat(result.hasErrors()).isTrue();
    }
}
