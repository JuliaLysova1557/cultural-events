package ru.fa.culturalevents.reporting;

import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

/** REST-контроллер журнала действий для администратора. */
@Validated
@RestController
@RequestMapping("/api/admin/audit")
public class AuditLogController {

    private final AuditLogService auditLogService;

    /**
     * Создаёт контроллер.
     * @param auditLogService сервис журнала
     */
    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    AuditLogResponse.Page findAll(
            @RequestParam(required = false) @Size(max = 64) String action,
            @RequestParam(required = false) @Size(max = 64) String entityType,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "50") @Min(1) @Max(100) int size
    ) {
        return auditLogService.findAll(action, entityType, page, size);
    }
}
