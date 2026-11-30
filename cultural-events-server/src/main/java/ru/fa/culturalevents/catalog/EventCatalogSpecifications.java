package ru.fa.culturalevents.catalog;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import ru.fa.culturalevents.domain.CulturalEvent;
import ru.fa.culturalevents.domain.EventSession;
import ru.fa.culturalevents.domain.EventStatus;
import ru.fa.culturalevents.domain.SessionStatus;

/** JPA-спецификации фильтров каталога: статус, строка поиска, категория и период сеансов. */
final class EventCatalogSpecifications {

    private EventCatalogSpecifications() {
    }

    static Specification<CulturalEvent> catalog(
            String query,
            Long categoryId,
            OffsetDateTime from,
            OffsetDateTime to
    ) {
        return (root, criteriaQuery, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(builder.equal(root.get("status"), EventStatus.PUBLISHED));

            if (query != null && !query.isBlank()) {
                String pattern = "%" + escapeLike(query.strip().toLowerCase()) + "%";
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("title")), pattern, '\\'),
                        builder.like(builder.lower(root.get("description")), pattern, '\\')
                ));
            }
            if (categoryId != null) {
                predicates.add(builder.equal(root.get("category").get("id"), categoryId));
            }
            if (from != null || to != null) {
                Subquery<Long> sessionExists = criteriaQuery.subquery(Long.class);
                Root<EventSession> session = sessionExists.from(EventSession.class);
                List<Predicate> sessionPredicates = new ArrayList<>();
                sessionPredicates.add(builder.equal(session.get("event"), root));
                sessionPredicates.add(builder.equal(session.get("status"), SessionStatus.SCHEDULED));
                if (from != null) {
                    sessionPredicates.add(builder.greaterThanOrEqualTo(session.get("startsAt"), from));
                }
                if (to != null) {
                    sessionPredicates.add(builder.lessThanOrEqualTo(session.get("startsAt"), to));
                }
                sessionExists.select(builder.literal(1L))
                        .where(sessionPredicates.toArray(Predicate[]::new));
                predicates.add(builder.exists(sessionExists));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
