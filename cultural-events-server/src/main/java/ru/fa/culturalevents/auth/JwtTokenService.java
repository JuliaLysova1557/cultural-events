package ru.fa.culturalevents.auth;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import ru.fa.culturalevents.domain.User;

/** Выпуск подписанных JWT с идентификатором, ролью и версией учётных данных пользователя. */
@Service
public class JwtTokenService {

    private final JwtEncoder jwtEncoder;
    private final Duration tokenLifetime;

    /**
     * Создаёт сервис выпуска токенов.
     * @param accessTokenMinutes access token minutes
     * @param jwtEncoder кодировщик jwt
     */
    public JwtTokenService(
            JwtEncoder jwtEncoder,
            @Value("${app.security.access-token-minutes}") long accessTokenMinutes
    ) {
        if (accessTokenMinutes < 1) {
            throw new IllegalArgumentException("Срок действия JWT должен быть положительным");
        }
        this.jwtEncoder = jwtEncoder;
        this.tokenLifetime = Duration.ofMinutes(accessTokenMinutes);
    }

    /**
     * Выпускает токен для пользователя.
     * @param user пользователь
     * @return значение токена и срок действия в секундах
     */
    public IssuedToken issue(User user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(tokenLifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("cultural-events-server")
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .subject(user.getEmail())
                .claim("uid", user.getId())
                .claim("credentialVersion", user.getCredentialVersion())
                .claim("role", user.getRole().getCode().name())
                .claim("name", user.getFullName())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, tokenLifetime.toSeconds());
    }

    /**
     * Выпущенный токен и время его жизни.
     * @param expiresInSeconds срок действия токена в секундах
     * @param value значение токена
     */
    public record IssuedToken(String value, long expiresInSeconds) {
    }
}
