package ru.fa.culturalevents.auth;

import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ru.fa.culturalevents.common.ServiceException;

/**
 * Восстановление доступа: приём заявок без раскрытия наличия аккаунта и сброс пароля администратором.
 */
@Service
public class PasswordRecoveryService {

    private final JdbcClient jdbcClient;
    private final PasswordEncoder passwordEncoder;
    private final SecureRandom random = new SecureRandom();

    /**
     * Создаёт сервис.
     * @param jdbcClient клиент для параметризованных SQL-запросов
     * @param passwordEncoder кодировщик BCrypt
     */
    public PasswordRecoveryService(JdbcClient jdbcClient, PasswordEncoder passwordEncoder) {
        this.jdbcClient = jdbcClient;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Создаёт не более одной открытой заявки на аккаунт и не сообщает, существует ли адрес.
     * @param email адрес электронной почты
     */
    @Transactional
    public void requestReset(String email) {
        jdbcClient.sql("""
                insert into password_reset_requests(user_id)
                select id from users where lower(email) = lower(:email)
                on conflict (user_id) do nothing
                """).param("email", email.strip()).update();
    }

    /**
     * Возвращает открытые заявки на сброс пароля.
     * @return заявки в порядке поступления
     */
    @Transactional(readOnly = true)
    public List<PendingRequest> pendingRequests() {
        return jdbcClient.sql("""
                select r.id, u.email, u.full_name, r.requested_at
                from password_reset_requests r join users u on u.id = r.user_id
                order by r.requested_at, r.id
                """).query((rs, rowNum) -> new PendingRequest(
                rs.getLong("id"), rs.getString("email"), rs.getString("full_name"),
                rs.getObject("requested_at", OffsetDateTime.class)
        )).list();
    }

    /**
     * Закрывает заявку, выдаёт случайный пароль, сохраняет его BCrypt-хеш, отзывает прежние
     * токены и пишет действие в журнал аудита — всё в одной транзакции.
     * @param adminId идентификатор администратора
     * @param requestId идентификатор заявки
     * @return новый пароль для передачи владельцу
     * @throws ServiceException 404, если заявка уже обработана
     */
    @Transactional
    public ResetResult resetPassword(long adminId, long requestId) {
        long userId = jdbcClient.sql("""
                delete from password_reset_requests where id = :id returning user_id
                """).param("id", requestId).query(Long.class).optional()
                .orElseThrow(() -> new ServiceException(HttpStatus.NOT_FOUND, "RESET_REQUEST_NOT_FOUND",
                        "Заявка уже обработана или удалена"));

        byte[] secret = new byte[18];
        random.nextBytes(secret);
        String password = "A7-" + Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
        jdbcClient.sql("""
                update users set password_hash = :hash, credential_version = credential_version + 1
                where id = :userId
                """).param("hash", passwordEncoder.encode(password)).param("userId", userId).update();
        jdbcClient.sql("""
                insert into audit_log(related_user_id, action, entity_type, entity_id)
                values (:adminId, 'USER_PASSWORD_RESET', 'USERS', :userId)
                """).param("adminId", adminId).param("userId", userId).update();
        return new ResetResult(password);
    }

    /**
     * Открытая заявка на сброс пароля.
     * @param email адрес электронной почты
     * @param fullName имя пользователя
     * @param id идентификатор записи
     * @param requestedAt время подачи заявки
     */
    public record PendingRequest(long id, String email, String fullName, OffsetDateTime requestedAt) {
    }

    /**
     * Новый пароль, выданный администратором; не выводится в журналы.
     * @param password пароль
     */
    public record ResetResult(String password) {
        /**
         * Скрывает пароль при печати объекта.
         * @return строка без пароля
         */
        @Override
        public String toString() {
            return "ResetResult[password=REDACTED]";
        }
    }
}
