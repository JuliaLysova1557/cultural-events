package ru.fa.culturalevents.organizer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.SessionStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.domain.Venue;
import ru.fa.culturalevents.repository.CategoryRepository;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.UserRepository;
import ru.fa.culturalevents.repository.VenueRepository;

class OrganizerEventServiceTest {

    private CulturalEventRepository eventRepository;
    private EventSessionRepository sessionRepository;
    private CategoryRepository categoryRepository;
    private VenueRepository venueRepository;
    private UserRepository userRepository;
    private OrganizerEventService service;

    @BeforeEach
    void setUp() {
        eventRepository = mock(CulturalEventRepository.class);
        sessionRepository = mock(EventSessionRepository.class);
        categoryRepository = mock(CategoryRepository.class);
        venueRepository = mock(VenueRepository.class);
        userRepository = mock(UserRepository.class);
        service = new OrganizerEventService(
                eventRepository, sessionRepository, categoryRepository, venueRepository, userRepository
        );
    }

    @Test
    void createsDraftForAuthenticatedOrganizer() {
        User organizer = mock(User.class);
        Category category = mock(Category.class);
        when(category.isActive()).thenReturn(true);
        when(category.getName()).thenReturn("Концерт");
        when(userRepository.findById(7L)).thenReturn(Optional.of(organizer));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(category));
        when(eventRepository.save(any(CulturalEvent.class))).thenAnswer(call -> call.getArgument(0));

        var result = service.create(7L, new OrganizerEventRequest(
                "  Вечер   музыки ", "Описание", 1L, 12
        ));

        assertThat(result.title()).isEqualTo("Вечер музыки");
        assertThat(result.status()).isEqualTo(EventStatus.DRAFT);
        verify(eventRepository).save(any(CulturalEvent.class));
    }

    @Test
    void cannotEditSubmittedEvent() {
        CulturalEvent event = mock(CulturalEvent.class);
        when(event.getStatus()).thenReturn(EventStatus.SUBMITTED);
        when(eventRepository.findByIdAndOrganizerId(10L, 7L)).thenReturn(Optional.of(event));

        assertThatThrownBy(() -> service.update(
                7L, 10L, new OrganizerEventRequest("Название", "Описание", 1L, 0)
        ))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("EVENT_NOT_EDITABLE"));

        verify(categoryRepository, never()).findById(any());
    }

    @Test
    void requiresSessionBeforeSubmission() {
        CulturalEvent event = mock(CulturalEvent.class);
        when(event.getStatus()).thenReturn(EventStatus.DRAFT);
        when(eventRepository.findByIdAndOrganizerId(10L, 7L)).thenReturn(Optional.of(event));
        when(sessionRepository.countByEventIdAndStatus(10L, SessionStatus.SCHEDULED)).thenReturn(0L);

        assertThatThrownBy(() -> service.submit(7L, 10L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("SESSION_REQUIRED"));
    }

    @Test
    void rejectsCapacityAboveVenueLimit() {
        CulturalEvent event = mock(CulturalEvent.class);
        Venue venue = mock(Venue.class);
        when(event.getStatus()).thenReturn(EventStatus.DRAFT);
        when(eventRepository.findByIdAndOrganizerId(10L, 7L)).thenReturn(Optional.of(event));
        when(venueRepository.findById(3L)).thenReturn(Optional.of(venue));
        when(venue.isActive()).thenReturn(true);
        when(venue.getCapacity()).thenReturn(100);

        assertThatThrownBy(() -> service.createSession(
                7L,
                10L,
                new OrganizerSessionRequest(
                        3L, OffsetDateTime.now().plusDays(2), OffsetDateTime.now().plusDays(2).plusHours(2), 101
                )
        ))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("CAPACITY_EXCEEDS_VENUE"));

        verify(sessionRepository, never()).save(any(EventSession.class));
    }

    @Test
    void rejectsAccessToAnotherOrganizersEvent() {
        when(eventRepository.findByIdAndOrganizerId(10L, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(7L, 10L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("EVENT_NOT_FOUND"));
    }
}
