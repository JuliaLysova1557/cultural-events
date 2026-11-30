package ru.fa.culturalevents.catalog;

import java.time.OffsetDateTime;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * REST-контроллер каталога опубликованных мероприятий с поиском, фильтрами, сортировкой и пагинацией.
 */
@Validated
@RestController
@RequestMapping("/api/events")
public class EventCatalogController {

    private final EventCatalogService catalogService;

    /**
     * Создаёт контроллер.
     * @param catalogService сервис каталога
     */
    public EventCatalogController(EventCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    EventCatalogResponse.Page findAll(
            @RequestParam(required = false) @Size(max = 200) String q,
            @RequestParam(required = false) @Positive Long categoryId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
            OffsetDateTime to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(50) int size,
            @RequestParam(defaultValue = "title") String sortBy,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return catalogService.findAll(q, categoryId, from, to, page, size, sortBy, direction);
    }

    @GetMapping("/{id}")
    EventCatalogResponse.Detail findById(@PathVariable @Positive Long id) {
        return catalogService.findById(id);
    }
}
