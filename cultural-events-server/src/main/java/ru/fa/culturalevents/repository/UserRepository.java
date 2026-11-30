package ru.fa.culturalevents.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import ru.fa.culturalevents.domain.User;

/** Репозиторий пользователей с поиском по почте без учёта регистра. */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Ищет пользователя по почте без учёта регистра.
     * @param email адрес почты
     * @return найденный пользователь
     */
    Optional<User> findByEmailIgnoreCase(String email);

    /**
     * Проверяет, зарегистрирована ли почта.
     * @param email адрес почты
     * @return true, если почта занята
     */
    boolean existsByEmailIgnoreCase(String email);

    /**
     * Ищет пользователей по имени или почте.
     * @param query строка поиска
     * @param pageable параметры страницы
     * @return страница пользователей
     */
    @EntityGraph(attributePaths = "role")
    @Query("""
            select u from User u
            where :query = ''
               or lower(u.email) like lower(concat('%', :query, '%'))
               or lower(u.fullName) like lower(concat('%', :query, '%'))
            """)
    Page<User> search(@Param("query") String query, Pageable pageable);

    /**
     * Загружает пользователя вместе с ролью.
     * @param id идентификатор пользователя
     * @return найденный пользователь
     */
    @EntityGraph(attributePaths = "role")
    @Query("select u from User u where u.id = :id")
    Optional<User> findWithRoleById(@Param("id") Long id);
}

