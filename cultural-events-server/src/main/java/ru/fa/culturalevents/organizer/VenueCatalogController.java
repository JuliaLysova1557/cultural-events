package ru.fa.culturalevents.organizer;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.fa.culturalevents.repository.VenueRepository;

/** REST-контроллер списка активных площадок для формы сеанса. */
@RestController
@RequestMapping("/api/venues")
public class VenueCatalogController {

    private final VenueRepository venueRepository;

    /**
     * Создаёт контроллер.
     * @param venueRepository репозиторий площадок
     */
    public VenueCatalogController(VenueRepository venueRepository) {
        this.venueRepository = venueRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<VenueResponse> findAll() {
        return venueRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(venue -> new VenueResponse(
                        venue.getId(), venue.getName(), venue.getAddress(), venue.getCapacity()
                ))
                .toList();
    }

    /** Площадка в ответе справочника. */
    record VenueResponse(Long id, String name, String address, int capacity) {
    }
}
