package ru.fa.culturalevents.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import ru.fa.culturalevents.domain.Role;
import ru.fa.culturalevents.domain.RoleCode;

/** Репозиторий ролей. */
public interface RoleRepository extends JpaRepository<Role, Long> {

    /**
     * Ищет роль по коду.
     * @param code код роли
     * @return найденная роль
     */
    Optional<Role> findByCode(RoleCode code);
}

