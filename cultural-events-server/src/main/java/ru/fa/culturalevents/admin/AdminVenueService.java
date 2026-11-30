package ru.fa.culturalevents.admin;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Venue;
import ru.fa.culturalevents.repository.EventSessionRepository;
import ru.fa.culturalevents.repository.VenueRepository;

/**
 * Бизнес-логика справочника площадок: уникальность пары «название — адрес» и запрет удаления используемой площадки.
 */
@Service
public class AdminVenueService {

    private final VenueRepository venueRepository;
    private final EventSessionRepository sessionRepository;

    /**
     * Создаёт сервис.
     * @param venueRepository репозиторий площадок
     * @param sessionRepository репозиторий сеансов для проверки связей
     */
    public AdminVenueService(VenueRepository venueRepository, EventSessionRepository sessionRepository) {
        this.venueRepository = venueRepository;
        this.sessionRepository = sessionRepository;
    }

    /**
     * Возвращает все площадки, отсортированные по названию.
     * @return список площадок
     */
    @Transactional(readOnly = true)
    public List<AdminVenueResponse> findAll() {
        return venueRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(AdminVenueResponse::from)
                .toList();
    }

    /**
     * Создаёт площадку.
     * @param request название, адрес и вместимость
     * @return созданная площадка
     * @throws ServiceException 409 при дубликате
     */
    @Transactional
    public AdminVenueResponse create(CreateVenueRequest request) {
        String name = request.name().strip();
        String address = request.address().strip();
        if (venueRepository.existsByNameIgnoreCaseAndAddressIgnoreCase(name, address)) {
            throw duplicateVenue();
        }
        try {
            return AdminVenueResponse.from(venueRepository.saveAndFlush(
                    new Venue(name, address, request.capacity())));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateVenue();
        }
    }

    /**
     * Изменяет площадку; вместимость нельзя сделать меньше, чем у существующих сеансов.
     * @param venueId идентификатор площадки
     * @param request новые значения
     * @return обновлённая площадка
     */
    @Transactional
    public AdminVenueResponse update(Long venueId, CreateVenueRequest request) {
        Venue venue = findVenue(venueId);
        String name = request.name().strip();
        String address = request.address().strip();
        if (venueRepository.existsByNameIgnoreCaseAndAddressIgnoreCaseAndIdNot(name, address, venueId)) {
            throw duplicateVenue();
        }
        venue.setName(name);
        venue.setAddress(address);
        venue.setCapacity(request.capacity());
        try {
            return AdminVenueResponse.from(venueRepository.saveAndFlush(venue));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateVenue();
        }
    }

    /**
     * Удаляет площадку, если она не используется в сеансах.
     * @param venueId идентификатор площадки
     * @throws ServiceException 409, если площадка используется
     */
    @Transactional
    public void delete(Long venueId) {
        Venue venue = findVenue(venueId);
        if (sessionRepository.existsByVenueId(venueId)) {
            throw new ServiceException(HttpStatus.CONFLICT, "VENUE_IN_USE",
                    "Нельзя удалить площадку: для неё уже созданы сеансы мероприятий");
        }
        venueRepository.delete(venue);
    }

    private Venue findVenue(Long venueId) {
        return venueRepository.findById(venueId).orElseThrow(() ->
                new ServiceException(HttpStatus.NOT_FOUND, "VENUE_NOT_FOUND", "Площадка не найдена"));
    }

    private static ServiceException duplicateVenue() {
        return new ServiceException(HttpStatus.CONFLICT, "VENUE_ALREADY_EXISTS",
                "Площадка с таким названием и адресом уже существует");
    }
}
