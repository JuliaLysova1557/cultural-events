package ru.fa.culturalevents.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Запрос на восстановление пароля по адресу почты.
 * @param email адрес электронной почты
 */
public record PasswordResetRequest(
        @NotBlank(message = "Укажите адрес электронной почты")
        @Email(message = "Введите корректный адрес электронной почты")
        @Size(max = 254, message = "Адрес электронной почты слишком длинный")
        String email
) {
}
