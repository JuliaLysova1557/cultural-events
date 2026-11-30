package ru.fa.culturalevents.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.repository.CulturalEventRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.RegistrationRepository;

class EventCatalogServiceTest {

    private CulturalEventRepository eventRepository;
    private EventSessionRepository sessionRepository;
    private EventCatalogService service;
    private RegistrationRepository registrationRepository;

    @BeforeEach
    void setUp() {
        eventRepository = mock(CulturalEventRepository.class);
        sessionRepository = mock(EventSessionRepository.class);
        registrationRepository = mock(RegistrationRepository.class);
        service = new EventCatalogService(eventRepository, sessionRepository, registrationRepository);
    }

    @Test
    @SuppressWarnings("unchecked")
    void returnsPublishedEventPage() {
        CulturalEvent event = mock(CulturalEvent.class);
        Category category = mock(Category.class);
        when(event.getId()).thenReturn(10L);
        when(event.getTitle()).thenReturn("Выставка русского искусства");
        when(event.getDescription()).thenReturn("Описание");
        when(event.getCategory()).thenReturn(category);
        when(category.getId()).thenReturn(2L);
        when(category.getName()).thenReturn("Выставки");
        when(eventRepository.findAll(any(Specification.class), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(event)));
        when(sessionRepository.findUpcomingForEvents(anyList(), any(OffsetDateTime.class)))
                .thenReturn(List.of());

        EventCatalogResponse.Page result = service.findAll(
                "искусство", 2L, null, null, 0, 20, "title", "asc"
        );

        assertThat(result.totalElements()).isEqualTo(1);
        assertThat(result.content()).singleElement().satisfies(summary -> {
            assertThat(summary.id()).isEqualTo(10L);
            assertThat(summary.category().name()).isEqualTo("Выставки");
            assertThat(summary.nextSession()).isNull();
        });
    }

    @Test
    void rejectsUnknownSortFieldBeforeDatabaseQuery() {
        assertThatThrownBy(() -> service.findAll(
                null, null, null, null, 0, 20, "organizer.passwordHash", "asc"
        ))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("INVALID_SORT_FIELD"));

        verify(eventRepository, never()).findAll(any(Specification.class), any(Pageable.class));
    }

    @Test
    void rejectsReversedDatePeriod() {
        OffsetDateTime now = OffsetDateTime.now();

        assertThatThrownBy(() -> service.findAll(
                null, null, now.plusDays(1), now, 0, 20, "title", "asc"
        ))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("INVALID_DATE_PERIOD"));
    }

    @Test
    void hidesDraftAndMissingEventsBehindSameNotFoundResponse() {
        when(eventRepository.findDetailedByIdAndStatus(any(), any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("EVENT_NOT_FOUND"));
    }
}
