package ru.fa.culturalevents.auth;

import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import ru.fa.culturalevents.repository.UserRepository;

/**
 * Дополнительная проверка JWT: пользователь существует, не заблокирован, а роль и версия учётных данных совпадают с токеном.
 */
@Component
public class JwtAccountValidator implements OAuth2TokenValidator<Jwt> {

    private static final OAuth2Error INVALID_ACCOUNT = new OAuth2Error(
            "invalid_token", "Учётная запись недоступна или права были изменены", null
    );

    private final UserRepository userRepository;

    /**
     * Создаёт валидатор.
     * @param userRepository репозиторий пользователей
     */
    public JwtAccountValidator(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Отклоняет токен, выданный до смены роли, блокировки или сброса пароля.
     * @param token проверяемый JWT
     * @return результат проверки
     */
    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        Number userId = token.getClaim("uid");
        Number credentialVersion = token.getClaim("credentialVersion");
        String role = token.getClaimAsString("role");
        if (userId == null || role == null) {
            return OAuth2TokenValidatorResult.failure(INVALID_ACCOUNT);
        }
        return userRepository.findWithRoleById(userId.longValue())
                .filter(user -> user.isEnabled() && user.getRole().getCode().name().equals(role)
                        && user.getCredentialVersion() == (credentialVersion == null ? 0 : credentialVersion.longValue()))
                .map(user -> OAuth2TokenValidatorResult.success())
                .orElseGet(() -> OAuth2TokenValidatorResult.failure(INVALID_ACCOUNT));
    }
}
