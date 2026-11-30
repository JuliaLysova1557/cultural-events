package ru.fa.culturalevents.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DomainStatusTest {

    @Test
    void requiredRolesAreDefined() {
        assertThat(RoleCode.values())
                .containsExactly(RoleCode.USER, RoleCode.ORGANIZER, RoleCode.ADMIN);
    }

    @Test
    void moderationStatusesMatchTechnicalSpecification() {
        assertThat(EventStatus.values())
                .containsExactly(
                        EventStatus.DRAFT,
                        EventStatus.SUBMITTED,
                        EventStatus.REJECTED,
                        EventStatus.PUBLISHED,
                        EventStatus.CANCELLED,
                        EventStatus.COMPLETED
                );
    }
}
