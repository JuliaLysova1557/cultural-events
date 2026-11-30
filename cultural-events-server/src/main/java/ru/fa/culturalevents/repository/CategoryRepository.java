package ru.fa.culturalevents.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.fa.culturalevents.domain.Category;

/** Репозиторий категорий. */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Возвращает активные категории по алфавиту.
     * @return активные категории
     */
    List<Category> findAllByActiveTrueOrderByNameAsc();

    /**
     * Ищет категорию по названию без учёта регистра.
     * @param name название
     * @return найденная категория
     */
    Optional<Category> findByNameIgnoreCase(String name);

    /**
     * Проверяет, занято ли название.
     * @param name название
     * @return true, если категория с таким названием есть
     */
    boolean existsByNameIgnoreCase(String name);

    /**
     * Проверяет, занято ли название другой категорией.
     * @param name название
     * @param id идентификатор изменяемой категории
     * @return true, если название занято
     */
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}

