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

import ru.fa.culturalevents.common.ServiceException;
import ru.fa.culturalevents.domain.Category;
import ru.fa.culturalevents.repository.CategoryRepository;
import ru.fa.culturalevents.repository.CulturalEventRepository;

class AdminCategoryServiceTest {

    private CategoryRepository categoryRepository;
    private CulturalEventRepository eventRepository;
    private AdminCategoryService service;

    @BeforeEach
    void setUp() {
        categoryRepository = mock(CategoryRepository.class);
        eventRepository = mock(CulturalEventRepository.class);
        service = new AdminCategoryService(categoryRepository, eventRepository);
    }

    @Test
    void createsNormalizedCategory() {
        when(categoryRepository.saveAndFlush(any(Category.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = service.create(new CreateCategoryRequest("  Театр  ", "  Спектакли и постановки  "));

        assertThat(result.name()).isEqualTo("Театр");
        assertThat(result.description()).isEqualTo("Спектакли и постановки");
    }

    @Test
    void rejectsDuplicateCategory() {
        when(categoryRepository.existsByNameIgnoreCase("Театр")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CreateCategoryRequest("Театр", null)))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("CATEGORY_ALREADY_EXISTS"));
    }

    @Test
    void updatesCategory() {
        Category category = new Category("Старое", null);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(category));
        when(categoryRepository.saveAndFlush(category)).thenReturn(category);

        var result = service.update(3L, new CreateCategoryRequest("Новое", "Описание"));

        assertThat(result.name()).isEqualTo("Новое");
        assertThat(result.description()).isEqualTo("Описание");
    }

    @Test
    void deletesUnusedCategory() {
        Category category = new Category("Категория", null);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(category));

        service.delete(4L);

        verify(categoryRepository).delete(category);
    }

    @Test
    void preventsDeletingUsedCategory() {
        Category category = new Category("Категория", null);
        when(categoryRepository.findById(4L)).thenReturn(Optional.of(category));
        when(eventRepository.existsByCategoryId(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(4L))
                .isInstanceOfSatisfying(ServiceException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("CATEGORY_IN_USE"));
    }

    @Test
    void returnsActiveCategories() {
        when(categoryRepository.findAllByActiveTrueOrderByNameAsc()).thenReturn(List.of(
                new Category("Выставка", null), new Category("Театр", null)));

        assertThat(service.findAll()).extracting(AdminCategoryResponse::name)
                .containsExactly("Выставка", "Театр");
    }
}
