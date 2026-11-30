package ru.fa.culturalevents.admin;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.constraints.Positive;

/** REST-контроллер справочника площадок для администратора. */
@RestController
@RequestMapping("/api/admin/venues")
public class AdminVenueController {

    private final AdminVenueService venueService;

    /**
     * Создаёт контроллер.
     * @param venueService сервис справочника площадок
     */
    public AdminVenueController(AdminVenueService venueService) {
        this.venueService = venueService;
    }

    @GetMapping
    List<AdminVenueResponse> findAll() {
        return venueService.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    AdminVenueResponse create(@Valid @RequestBody CreateVenueRequest request) {
        return venueService.create(request);
    }

    @PutMapping("/{venueId}")
    AdminVenueResponse update(
            @PathVariable @Positive Long venueId,
            @Valid @RequestBody CreateVenueRequest request
    ) {
        return venueService.update(venueId, request);
    }

    @DeleteMapping("/{venueId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable @Positive Long venueId) {
        venueService.delete(venueId);
    }
}

/** Данные формы площадки с ограничениями Bean Validation. */
record CreateVenueRequest(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 300) String address,
        @Min(1) @Max(100000) int capacity
) {
}

/** Площадка в ответе административного API. */
record AdminVenueResponse(Long id, String name, String address, int capacity) {
    static AdminVenueResponse from(ru.fa.culturalevents.domain.Venue venue) {
        return new AdminVenueResponse(venue.getId(), venue.getName(), venue.getAddress(), venue.getCapacity());
    }
}
