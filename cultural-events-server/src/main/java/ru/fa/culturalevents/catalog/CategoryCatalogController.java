package ru.fa.culturalevents.catalog;

import java.util.List;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import ru.fa.culturalevents.repository.CategoryRepository;

/** REST-контроллер списка активных категорий для фильтра каталога. */
@RestController
@RequestMapping("/api/categories")
public class CategoryCatalogController {

    private final CategoryRepository categoryRepository;

    /**
     * Создаёт контроллер.
     * @param categoryRepository репозиторий категорий
     */
    public CategoryCatalogController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    @Transactional(readOnly = true)
    List<CategoryResponse> findAll() {
        return categoryRepository.findAllByActiveTrueOrderByNameAsc().stream()
                .map(category -> new CategoryResponse(
                        category.getId(),
                        category.getName(),
                        category.getDescription()
                ))
                .toList();
    }

    /** Категория в ответе каталога. */
    record CategoryResponse(Long id, String name, String description) {
    }
}
