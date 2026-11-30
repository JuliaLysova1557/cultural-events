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
import org.mockito.ArgumentCaptor;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Venue;
import ru.fa.culturalevents.repository.VenueRepository;
import ru.fa.culturalevents.repository.EventSessionRepository;

class AdminVenueServiceTest {

    private VenueRepository venueRepository;
    private EventSessionRepository sessionRepository;
    private AdminVenueService service;

    @BeforeEach
    void setUp() {
        venueRepository = mock(VenueRepository.class);
        sessionRepository = mock(EventSessionRepository.class);
        service = new AdminVenueService(venueRepository, sessionRepository);
    }

    @Test
    void createsVenueWithNormalizedValues() {
        when(venueRepository.saveAndFlush(any(Venue.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateVenueRequest(
                "  Театральный зал  ", "  ул. Центральная, 10  ", 350));

        ArgumentCaptor<Venue> venue = ArgumentCaptor.forClass(Venue.class);
        verify(venueRepository).saveAndFlush(venue.capture());
        assertThat(venue.getValue().getName()).isEqualTo("Театральный зал");
        assertThat(venue.getValue().getAddress()).isEqualTo("ул. Центральная, 10");
        assertThat(result.capacity()).isEqualTo(350);
    }

    @Test
    void rejectsDuplicateVenue() {
        when(venueRepository.existsByNameIgnoreCaseAndAddressIgnoreCase("Зал", "Адрес"))
                .thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateVenueRequest("Зал", "Адрес", 100)))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("VENUE_ALREADY_EXISTS"));
    }

    @Test
    void returnsActiveVenues() {
        when(venueRepository.findAllByActiveTrueOrderByNameAsc()).thenReturn(List.of(
                new Venue("Большой зал", "ул. Первая, 1", 500),
                new Venue("Малый зал", "ул. Вторая, 2", 80)));

        assertThat(service.findAll()).extracting(AdminVenueResponse::name)
                .containsExactly("Большой зал", "Малый зал");
    }

    @Test
    void updatesVenue() {
        Venue venue = new Venue("Старое название", "Старый адрес", 50);
        when(venueRepository.findById(7L)).thenReturn(Optional.of(venue));
        when(venueRepository.saveAndFlush(venue)).thenReturn(venue);

        var result = service.update(7L, new CreateVenueRequest("Новый зал", "Новый адрес", 200));

        assertThat(result.name()).isEqualTo("Новый зал");
        assertThat(result.address()).isEqualTo("Новый адрес");
        assertThat(result.capacity()).isEqualTo(200);
    }

    @Test
    void deletesUnusedVenue() {
        Venue venue = new Venue("Зал", "Адрес", 100);
        when(venueRepository.findById(9L)).thenReturn(Optional.of(venue));

        service.delete(9L);

        verify(venueRepository).delete(venue);
    }

    @Test
    void preventsDeletingVenueUsedBySessions() {
        Venue venue = new Venue("Зал", "Адрес", 100);
        when(venueRepository.findById(9L)).thenReturn(Optional.of(venue));
        when(sessionRepository.existsByVenueId(9L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(9L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("VENUE_IN_USE"));
    }
}
