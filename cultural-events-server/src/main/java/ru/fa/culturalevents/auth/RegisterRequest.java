package ru.fa.culturalevents.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Данные регистрации с проверкой формата почты и сложности пароля.
 * @param email адрес электронной почты
 * @param fullName имя пользователя
 * @param password пароль
 */
public record RegisterRequest(
        @NotBlank(message = "Укажите адрес электронной почты")
        @Email(message = "Введите корректный адрес электронной почты")
        @Size(max = 254, message = "Адрес электронной почты слишком длинный")
        String email,

        @NotBlank(message = "Укажите пароль")
        @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
        @Pattern(
                regexp = "^(?=.*[A-Za-zА-Яа-яЁё])(?=.*\\d).+$",
                message = "Пароль должен содержать буквы и цифры"
        )
        String password,

        @NotBlank(message = "Укажите имя")
        @Size(min = 2, max = 200, message = "Имя должно содержать от 2 до 200 символов")
        String fullName
) {
}
