package ru.fa.culturalevents.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.fa.culturalevents.domain.Venue;

/** Репозиторий площадок. */
public interface VenueRepository extends JpaRepository<Venue, Long> {

    /**
     * Возвращает активные площадки по алфавиту.
     * @return активные площадки
     */
    List<Venue> findAllByActiveTrueOrderByNameAsc();

    /**
     * Проверяет, есть ли площадка с таким названием и адресом.
     * @param name название
     * @param address адрес
     * @return true, если площадка есть
     */
    boolean existsByNameIgnoreCaseAndAddressIgnoreCase(String name, String address);

    /**
     * Проверяет дубликат среди других площадок.
     * @param name название
     * @param address адрес
     * @param id идентификатор изменяемой площадки
     * @return true, если дубликат есть
     */
    boolean existsByNameIgnoreCaseAndAddressIgnoreCaseAndIdNot(String name, String address, Long id);
}

