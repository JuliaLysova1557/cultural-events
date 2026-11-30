package ru.fa.culturalevents.common;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;

import jakarta.validation.ConstraintViolationException;

/**
 * Преобразует исключения сервера в ApiError, чтобы клиент всегда получал понятное сообщение.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /** Создаётся контейнером Spring. */
    public GlobalExceptionHandler() {
    }

    @ExceptionHandler(ConstraintViolationException.class)
    ResponseEntity<ApiError> handleConstraintViolation(
            ConstraintViolationException exception,
            ServletWebRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getConstraintViolations().forEach(violation -> {
            String path = violation.getPropertyPath().toString();
            String field = path.substring(path.lastIndexOf('.') + 1);
            fieldErrors.putIfAbsent(field, violation.getMessage());
        });
        return error(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Проверьте параметры запроса",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(ServiceException.class)
    ResponseEntity<ApiError> handleServiceException(
            ServiceException exception,
            ServletWebRequest request
    ) {
        return error(
                exception.getStatus(),
                exception.getCode(),
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(
            MethodArgumentNotValidException exception,
            ServletWebRequest request
    ) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        exception.getBindingResult().getFieldErrors().forEach(error ->
                fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));

        return error(
                HttpStatus.BAD_REQUEST,
                "VALIDATION_ERROR",
                "Проверьте заполнение полей",
                request,
                fieldErrors
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> handleIllegalArgument(
            IllegalArgumentException exception,
            ServletWebRequest request
    ) {
        return error(
                HttpStatus.BAD_REQUEST,
                "INVALID_ARGUMENT",
                exception.getMessage(),
                request,
                Map.of()
        );
    }

    private ResponseEntity<ApiError> error(
            HttpStatus status,
            String code,
            String message,
            ServletWebRequest request,
            Map<String, String> fieldErrors
    ) {
        ApiError body = new ApiError(
                OffsetDateTime.now(),
                status.value(),
                code,
                message,
                request.getRequest().getRequestURI(),
                fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }
}

