package ru.fa.culturalevents.auth;

import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.RoleRepository;
import ru.fa.culturalevents.repository.UserRepository;

/** Регистрация и вход пользователей; пароли хранятся только в виде BCrypt-хеша. */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;

    /**
     * Создаёт сервис аутентификации.
     * @param jwtTokenService сервис jwtToken
     * @param passwordEncoder кодировщик password
     * @param roleRepository репозиторий role
     * @param userRepository репозиторий user
     */
    public AuthService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService
    ) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
    }

    /**
     * Регистрирует пользователя с ролью USER и сразу выдаёт токен.
     * @param request почта, имя и пароль
     * @return токен и сведения о пользователе
     * @throws ServiceException 409, если почта уже зарегистрирована
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ServiceException(
                    HttpStatus.CONFLICT,
                    "EMAIL_ALREADY_REGISTERED",
                    "Пользователь с таким адресом электронной почты уже зарегистрирован"
            );
        }

        Role userRole = roleRepository.findByCode(RoleCode.USER)
                .orElseThrow(() -> new IllegalStateException("В базе данных отсутствует роль USER"));
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(normalizeFullName(request.fullName()));
        user.setRole(userRole);
        user.setEnabled(true);
        return response(userRepository.save(user));
    }

    /**
     * Проверяет почту и пароль и выдаёт JWT.
     * @param request учётные данные
     * @return токен и сведения о пользователе
     * @throws ServiceException 401 при неверных данных или заблокированной учётной записи
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(AuthService::invalidCredentials);
        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }
        return response(user);
    }

    private AuthResponse response(User user) {
        JwtTokenService.IssuedToken token = jwtTokenService.issue(user);
        return new AuthResponse(
                token.value(),
                "Bearer",
                token.expiresInSeconds(),
                new AuthResponse.UserInfo(
                        user.getId(),
                        user.getEmail(),
                        user.getFullName(),
                        user.getRole().getCode()
                )
        );
    }

    private static String normalizeEmail(String email) {
        return email.strip().toLowerCase(Locale.ROOT);
    }

    private static String normalizeFullName(String fullName) {
        return fullName.strip().replaceAll("\\s+", " ");
    }

    private static ServiceException invalidCredentials() {
        return new ServiceException(
                HttpStatus.UNAUTHORIZED,
                "INVALID_CREDENTIALS",
                "Неверный адрес электронной почты или пароль"
        );
    }
}
