package ru.fa.culturalevents.registration;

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
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.Registration;
import ru.fa.culturalevents.domain.RegistrationStatus;
import ru.fa.culturalevents.domain.SessionStatus;
import ru.fa.culturalevents.domain.User;
import ru.fa.culturalevents.domain.Venue;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.RegistrationRepository;
import ru.fa.culturalevents.repository.UserRepository;

class RegistrationServiceTest {

    private RegistrationRepository registrationRepository;
    private EventSessionRepository sessionRepository;
    private UserRepository userRepository;
    private RegistrationService service;

    @BeforeEach
    void setUp() {
        registrationRepository = mock(RegistrationRepository.class);
        sessionRepository = mock(EventSessionRepository.class);
        userRepository = mock(UserRepository.class);
        service = new RegistrationService(registrationRepository, sessionRepository, userRepository);
    }

    @Test
    void registersWhenSeatIsAvailable() {
        EventSession session = availableSession(2);
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(session));
        when(registrationRepository.findBySessionIdAndUserId(10L, 5L)).thenReturn(Optional.empty());
        when(registrationRepository.countBySessionIdAndStatus(10L, RegistrationStatus.ACTIVE)).thenReturn(1L);
        when(userRepository.findById(5L)).thenReturn(Optional.of(mock(User.class)));
        when(registrationRepository.save(any(Registration.class))).thenAnswer(call -> call.getArgument(0));

        RegistrationResponse result = service.register(5L, 10L);

        assertThat(result.status()).isEqualTo(RegistrationStatus.ACTIVE);
        assertThat(result.availableSeats()).isZero();
        verify(registrationRepository).save(any(Registration.class));
    }

    @Test
    void rejectsRegistrationWhenSessionIsFull() {
        EventSession session = availableSession(1);
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(session));
        when(registrationRepository.findBySessionIdAndUserId(10L, 5L)).thenReturn(Optional.empty());
        when(registrationRepository.countBySessionIdAndStatus(10L, RegistrationStatus.ACTIVE)).thenReturn(1L);

        assertThatThrownBy(() -> service.register(5L, 10L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("SESSION_FULL"));

        verify(registrationRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateActiveRegistration() {
        EventSession session = availableSession(10);
        Registration existing = mock(Registration.class);
        when(existing.getStatus()).thenReturn(RegistrationStatus.ACTIVE);
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(session));
        when(registrationRepository.findBySessionIdAndUserId(10L, 5L))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.register(5L, 10L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("ALREADY_REGISTERED"));
    }

    @Test
    void reactivatesCancelledRegistration() {
        EventSession session = availableSession(10);
        Registration existing = mock(Registration.class);
        when(existing.getStatus()).thenReturn(RegistrationStatus.CANCELLED);
        when(existing.getSession()).thenReturn(session);
        when(sessionRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(session));
        when(registrationRepository.findBySessionIdAndUserId(10L, 5L))
                .thenReturn(Optional.of(existing));
        when(registrationRepository.countBySessionIdAndStatus(10L, RegistrationStatus.ACTIVE)).thenReturn(2L);
        when(registrationRepository.save(existing)).thenReturn(existing);

        service.register(5L, 10L);

        verify(existing).setStatus(RegistrationStatus.ACTIVE);
        verify(existing).setCancelledAt(null);
    }

    @Test
    void returnsOnlyCurrentUsersRegistrations() {
        when(registrationRepository.findDetailedByUserIdOrderByRegisteredAtDesc(5L))
                .thenReturn(List.of());

        assertThat(service.findMine(5L)).isEmpty();
        verify(registrationRepository).findDetailedByUserIdOrderByRegisteredAtDesc(5L);
    }

    private static EventSession availableSession(int capacity) {
        EventSession session = mock(EventSession.class);
        CulturalEvent event = mock(CulturalEvent.class);
        Venue venue = mock(Venue.class);
        when(session.getId()).thenReturn(10L);
        when(session.getStatus()).thenReturn(SessionStatus.SCHEDULED);
        when(session.getStartsAt()).thenReturn(OffsetDateTime.now().plusDays(5));
        when(session.getEndsAt()).thenReturn(OffsetDateTime.now().plusDays(5).plusHours(2));
        when(session.getCapacity()).thenReturn(capacity);
        when(session.getEvent()).thenReturn(event);
        when(session.getVenue()).thenReturn(venue);
        when(event.getStatus()).thenReturn(EventStatus.PUBLISHED);
        return session;
    }
}
