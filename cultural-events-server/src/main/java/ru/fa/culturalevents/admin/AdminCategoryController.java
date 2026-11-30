package ru.fa.culturalevents.admin;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST-контроллер справочника категорий для администратора: список, создание, изменение и удаление.
 */
@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

    private final AdminCategoryService categoryService;

    /**
     * Создаёт контроллер.
     * @param categoryService сервис справочника категорий
     */
    public AdminCategoryController(AdminCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    List<AdminCategoryResponse> findAll() {
        return categoryService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminCategoryResponse create(@Valid @RequestBody CreateCategoryRequest request) {
        return categoryService.create(request);
    }

    @PutMapping("/{categoryId}")
    AdminCategoryResponse update(
            @PathVariable @Positive Long categoryId,
            @Valid @RequestBody CreateCategoryRequest request
    ) {
        return categoryService.update(categoryId, request);
    }

    @DeleteMapping("/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable @Positive Long categoryId) {
        categoryService.delete(categoryId);
    }
}

/** Данные формы категории с ограничениями Bean Validation. */
record CreateCategoryRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 500) String description
) {
}

/** Категория в ответе административного API. */
record AdminCategoryResponse(Long id, String name, String description) {
    static AdminCategoryResponse from(ru.fa.culturalevents.domain.Category category) {
        return new AdminCategoryResponse(category.getId(), category.getName(), category.getDescription());
    }
}
