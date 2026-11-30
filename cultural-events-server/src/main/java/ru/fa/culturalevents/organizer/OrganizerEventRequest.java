package ru.fa.culturalevents.organizer;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Данные карточки мероприятия от организатора.
 * @param ageLimit возрастное ограничение
 * @param categoryId category id
 * @param description описание
 * @param title название мероприятия
 */
public record OrganizerEventRequest(
        @NotBlank(message = "Укажите название мероприятия")
        @Size(max = 200, message = "Название не должно превышать 200 символов")
        String title,

        @NotBlank(message = "Укажите описание мероприятия")
        @Size(max = 10_000, message = "Описание не должно превышать 10000 символов")
        String description,

        @NotNull(message = "Выберите категорию")
        @Positive(message = "Идентификатор категории должен быть положительным")
        Long categoryId,

        @Min(value = 0, message = "Возрастное ограничение не может быть отрицательным")
        @Max(value = 18, message = "Возрастное ограничение не может превышать 18")
        int ageLimit
) {
}
