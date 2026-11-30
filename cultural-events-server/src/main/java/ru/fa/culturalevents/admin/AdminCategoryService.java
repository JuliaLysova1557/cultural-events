package ru.fa.culturalevents.admin;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.repository.CategoryRepository;
import ru.fa.culturalevents.repository.CulturalEventRepository;

/**
 * Бизнес-логика справочника категорий: проверка уникальности названия и запрет удаления используемой категории.
 */
@Service
public class AdminCategoryService {

    private final CategoryRepository categoryRepository;
    private final CulturalEventRepository eventRepository;

    /**
     * Создаёт сервис.
     * @param categoryRepository репозиторий категорий
     * @param eventRepository репозиторий мероприятий для проверки связей
     */
    public AdminCategoryService(CategoryRepository categoryRepository, CulturalEventRepository eventRepository) {
        this.categoryRepository = categoryRepository;
        this.eventRepository = eventRepository;
    }

    /**
     * Возвращает все категории, отсортированные по названию.
     * @return список категорий
     */
    @Transactional(readOnly = true)
    public List<AdminCategoryResponse> findAll() {
        return categoryRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(AdminCategoryResponse::from)
                .toList();
    }

    /**
     * Создаёт категорию с уникальным названием.
     * @param request название и описание
     * @return созданная категория
     * @throws ServiceException 409, если название уже занято
     */
    @Transactional
    public AdminCategoryResponse create(CreateCategoryRequest request) {
        String name = request.name().strip();
        if (categoryRepository.existsByNameIgnoreCase(name)) throw duplicateCategory();
        try {
            return AdminCategoryResponse.from(categoryRepository.saveAndFlush(
                    new Category(name, normalizeDescription(request.description()))));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateCategory();
        }
    }

    /**
     * Изменяет название и описание категории.
     * @param categoryId идентификатор категории
     * @param request новые значения
     * @return обновлённая категория
     * @throws ServiceException 404, если категория не найдена, или 409 при дубликате названия
     */
    @Transactional
    public AdminCategoryResponse update(Long categoryId, CreateCategoryRequest request) {
        Category category = findCategory(categoryId);
        String name = request.name().strip();
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, categoryId)) throw duplicateCategory();
        category.setName(name);
        category.setDescription(normalizeDescription(request.description()));
        try {
            return AdminCategoryResponse.from(categoryRepository.saveAndFlush(category));
        } catch (DataIntegrityViolationException exception) {
            throw duplicateCategory();
        }
    }

    /**
     * Удаляет категорию, если на неё не ссылаются мероприятия.
     * @param categoryId идентификатор категории
     * @throws ServiceException 409, если категория используется
     */
    @Transactional
    public void delete(Long categoryId) {
        Category category = findCategory(categoryId);
        if (eventRepository.existsByCategoryId(categoryId)) {
            throw new ServiceException(HttpStatus.CONFLICT, "CATEGORY_IN_USE",
                    "Нельзя удалить категорию: она используется в мероприятиях");
        }
        categoryRepository.delete(category);
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId).orElseThrow(() ->
                new ServiceException(HttpStatus.NOT_FOUND, "CATEGORY_NOT_FOUND", "Категория не найдена"));
    }

    private static String normalizeDescription(String description) {
        return description == null || description.isBlank() ? null : description.strip();
    }

    private static ServiceException duplicateCategory() {
        return new ServiceException(HttpStatus.CONFLICT, "CATEGORY_ALREADY_EXISTS",
                "Категория с таким названием уже существует");
    }
}
