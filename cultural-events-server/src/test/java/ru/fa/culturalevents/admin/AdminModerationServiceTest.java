package ru.fa.culturalevents.admin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.UserRepository;

class AdminModerationServiceTest {

    private CulturalEventRepository eventRepository;
    private EventSessionRepository sessionRepository;
    private UserRepository userRepository;
    private AdminModerationService service;

    @BeforeEach
    void setUp() {
        eventRepository = mock(CulturalEventRepository.class);
        sessionRepository = mock(EventSessionRepository.class);
        userRepository = mock(UserRepository.class);
        service = new AdminModerationService(eventRepository, sessionRepository, userRepository);
    }

    @Test
    void approvesOnlySubmittedEvent() {
        CulturalEvent event = submittedEvent();
        User admin = mock(User.class);
        when(eventRepository.findByIdForModeration(10L)).thenReturn(Optional.of(event));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(sessionRepository.findAllByEventIdOrderByStartsAtAsc(any())).thenReturn(List.of());

        service.approve(1L, 10L);

        verify(event).setStatus(EventStatus.PUBLISHED);
        verify(event).setModeratedBy(admin);
        verify(event).setModeratedAt(any());
    }

    @Test
    void storesTrimmedRejectionReason() {
        CulturalEvent event = submittedEvent();
        when(eventRepository.findByIdForModeration(10L)).thenReturn(Optional.of(event));
        when(userRepository.findById(1L)).thenReturn(Optional.of(mock(User.class)));
        when(sessionRepository.findAllByEventIdOrderByStartsAtAsc(any())).thenReturn(List.of());

        service.reject(1L, 10L, "  Уточните описание  ");

        verify(event).setStatus(EventStatus.REJECTED);
        verify(event).setModerationComment("Уточните описание");
    }

    @Test
    void rejectsRepeatedModeration() {
        CulturalEvent event = mock(CulturalEvent.class);
        when(event.getStatus()).thenReturn(EventStatus.PUBLISHED);
        when(eventRepository.findByIdForModeration(10L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.approve(1L, 10L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("EVENT_NOT_AWAITING_MODERATION"));
    }

    private static CulturalEvent submittedEvent() {
        CulturalEvent event = mock(CulturalEvent.class);
        Category category = mock(Category.class);
        User organizer = mock(User.class);
        when(event.getId()).thenReturn(10L);
        when(event.getStatus()).thenReturn(EventStatus.SUBMITTED);
        when(event.getCategory()).thenReturn(category);
        when(event.getOrganizer()).thenReturn(organizer);
        return event;
    }
}
