package ru.fa.culturalevents.organizer;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;

/**
 * REST-контроллер кабинета организатора: мероприятия, сеансы, отправка на модерацию и статистика.
 */
@Validated
@RestController
@RequestMapping("/api/organizer/events")
public class OrganizerEventController {

    private final OrganizerEventService eventService;

    /**
     * Создаёт контроллер.
     * @param eventService сервис мероприятий организатора
     */
    public OrganizerEventController(OrganizerEventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    List<OrganizerEventResponse.Summary> findAll(@AuthenticationPrincipal Jwt jwt) {
        return eventService.findAll(userId(jwt));
    }

    @GetMapping("/{eventId}")
    OrganizerEventResponse.Detail findById(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId
    ) {
        return eventService.findById(userId(jwt), eventId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    OrganizerEventResponse.Detail create(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody OrganizerEventRequest request
    ) {
        return eventService.create(userId(jwt), request);
    }

    @PutMapping("/{eventId}")
    OrganizerEventResponse.Detail update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId,
            @Valid @RequestBody OrganizerEventRequest request
    ) {
        return eventService.update(userId(jwt), eventId, request);
    }

    @DeleteMapping("/{eventId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId
    ) {
        eventService.delete(userId(jwt), eventId);
    }

    @PostMapping("/{eventId}/submit")
    OrganizerEventResponse.Detail submit(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId
    ) {
        return eventService.submit(userId(jwt), eventId);
    }

    @PostMapping("/{eventId}/sessions")
    @ResponseStatus(HttpStatus.CREATED)
    OrganizerEventResponse.Session createSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId,
            @Valid @RequestBody OrganizerSessionRequest request
    ) {
        return eventService.createSession(userId(jwt), eventId, request);
    }

    @PutMapping("/{eventId}/sessions/{sessionId}")
    OrganizerEventResponse.Session updateSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId,
            @PathVariable @Positive Long sessionId,
            @Valid @RequestBody OrganizerSessionRequest request
    ) {
        return eventService.updateSession(userId(jwt), eventId, sessionId, request);
    }

    @DeleteMapping("/{eventId}/sessions/{sessionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteSession(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long eventId,
            @PathVariable @Positive Long sessionId
    ) {
        eventService.deleteSession(userId(jwt), eventId, sessionId);
    }

    private static Long userId(Jwt jwt) {
        Number value = jwt.getClaim("uid");
        return value.longValue();
    }
}
