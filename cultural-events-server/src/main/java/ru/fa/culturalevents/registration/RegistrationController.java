package ru.fa.culturalevents.registration;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Positive;

/** REST-контроллер записи на сеансы, отмены и списка собственных регистраций. */
@Validated
@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

    private final RegistrationService registrationService;

    /**
     * Создаёт контроллер.
     * @param registrationService сервис регистраций
     */
    public RegistrationController(RegistrationService registrationService) {
        this.registrationService = registrationService;
    }

    @GetMapping("/me")
    List<RegistrationResponse> findMine(@AuthenticationPrincipal Jwt jwt) {
        return registrationService.findMine(userId(jwt));
    }

    @PostMapping("/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.CREATED)
    RegistrationResponse register(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long sessionId
    ) {
        return registrationService.register(userId(jwt), sessionId);
    }

    @DeleteMapping("/{registrationId}")
    RegistrationResponse cancel(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long registrationId
    ) {
        return registrationService.cancel(userId(jwt), registrationId);
    }

    private static Long userId(Jwt jwt) {
        return ((Number) jwt.getClaim("uid")).longValue();
    }
}
