package ru.fa.culturalevents.admin;

import java.util.List;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import ru.fa.culturalevents.auth.PasswordRecoveryService;

/** REST-контроллер управления пользователями и заявками на сброс пароля. */
@Validated
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService userService;
    private final PasswordRecoveryService passwordRecoveryService;

    /**
     * Создаёт контроллер.
     * @param userService сервис пользователей
     * @param passwordRecoveryService сервис восстановления доступа
     */
    public AdminUserController(AdminUserService userService, PasswordRecoveryService passwordRecoveryService) {
        this.userService = userService;
        this.passwordRecoveryService = passwordRecoveryService;
    }

    @GetMapping("/password-reset-requests")
    List<PasswordRecoveryService.PendingRequest> passwordResetRequests() {
        return passwordRecoveryService.pendingRequests();
    }

    @PostMapping("/password-reset-requests/{requestId}/reset")
    ResponseEntity<PasswordRecoveryService.ResetResult> resetPassword(
            @AuthenticationPrincipal Jwt jwt, @PathVariable @Positive long requestId
    ) {
        Number adminId = jwt.getClaim("uid");
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(passwordRecoveryService.resetPassword(adminId.longValue(), requestId));
    }

    @GetMapping
    AdminUserResponse.Page findAll(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size
    ) {
        return userService.findAll(q, page, size);
    }

    @PatchMapping("/{userId}")
    AdminUserResponse.UserInfo update(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable @Positive Long userId,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        Long adminId = ((Number) jwt.getClaim("uid")).longValue();
        return userService.update(adminId, userId, request);
    }
}
