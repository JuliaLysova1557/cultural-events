package ru.fa.culturalevents.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Учётные данные для входа.
 * @param email адрес электронной почты
 * @param password пароль
 */
public record LoginRequest(
        @NotBlank(message = "Укажите адрес электронной почты")
        @Email(message = "Введите корректный адрес электронной почты")
        @Size(max = 254, message = "Адрес электронной почты слишком длинный")
        String email,

        @NotBlank(message = "Укажите пароль")
        @Size(max = 72, message = "Пароль не должен превышать 72 символа")
        String password
) {
}
