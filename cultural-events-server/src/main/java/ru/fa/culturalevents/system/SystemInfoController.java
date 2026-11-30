package ru.fa.culturalevents.system;

import java.time.OffsetDateTime;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Служебный REST-контроллер проверки запуска сервера. */
@RestController
@RequestMapping("/api/system")
public class SystemInfoController {

    /** Создаётся контейнером Spring. */
    public SystemInfoController() {
    }

    /**
     * Возвращает имя и состояние сервиса.
     * @return сведения о сервере
     */
    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        return ResponseEntity.ok(Map.of(
                "name", "cultural-events-server",
                "status", "UP",
                "time", OffsetDateTime.now()
        ));
    }
}
