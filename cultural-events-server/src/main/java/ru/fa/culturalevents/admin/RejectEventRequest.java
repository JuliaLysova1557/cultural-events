package ru.fa.culturalevents.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Запрос на возврат мероприятия с обязательной причиной до 1000 символов.
 * @param reason причина возврата
 */
public record RejectEventRequest(
        @NotBlank(message = "Укажите причину отклонения")
        @Size(max = 1000, message = "Причина отклонения не должна превышать 1000 символов")
        String reason
) {
}
