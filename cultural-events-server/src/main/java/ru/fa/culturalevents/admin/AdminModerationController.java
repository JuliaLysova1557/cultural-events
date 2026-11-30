package ru.fa.culturalevents.admin;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * REST-контроллер очереди модерации: просмотр, публикация и возврат мероприятий на доработку.
 */
@Validated
@RestController
@RequestMapping("/api/admin/moderation/events")
public class AdminModerationController {

    private final AdminModerationService moderationService;

    /**
     * Создаёт контроллер.
     * @param moderationService сервис модерации
     */
    public AdminModerationController(AdminModerationService moderationService) {
        this.moderationService = moderationService;
    }

    @GetMapping
    List<AdminModerationResponse.Summary> queue() {
        return moderationService.queue();
    }

    @GetMapping("/{eventId}")
    AdminModerationResponse.Detail findById(@PathVariable @Positive Long eventId) {
        return moderationService.findById(eventId);
    }

    @PostMapping("/{eventId}/approve")
    AdminModerationResponse.Detail approve(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId
    ) {
        return moderationService.approve(userId(jwt), eventId);
    }

    @PostMapping("/{eventId}/reject")
    AdminModerationResponse.Detail reject(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId,
            @Valid @RequestBody RejectEventRequest request
    ) {
        return moderationService.reject(userId(jwt), eventId, request.reason());
    }

    private static Long userId(Jwt jwt) {
        return ((Number) jwt.getClaim("uid")).longValue();
    }
}
