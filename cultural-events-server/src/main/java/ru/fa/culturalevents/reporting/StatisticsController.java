package ru.fa.culturalevents.reporting;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST-контроллер статистики администратора и организатора. */
@RestController
public class StatisticsController {

    private final StatisticsService statisticsService;

    /**
     * Создаёт контроллер.
     * @param statisticsService сервис статистики
     */
    public StatisticsController(StatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping("/api/admin/statistics")
    StatisticsResponse.Admin adminStatistics() {
        return statisticsService.adminStatistics();
    }

    @GetMapping("/api/organizer/statistics")
    StatisticsResponse.Organizer organizerStatistics(@AuthenticationPrincipal Jwt jwt) {
        return statisticsService.organizerStatistics(((Number) jwt.getClaim("uid")).longValue());
    }
}
