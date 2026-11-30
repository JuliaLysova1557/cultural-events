package ru.fa.culturalevents.reporting;

import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Чтение журнала аудита параметризованными SQL-запросами с фильтрами. */
@Service
public class AuditLogService {

    private static final String FILTER = """
            where (:action = '' or a.action = :action)
              and (:entityType = '' or a.entity_type = :entityType)
            """;

    private final JdbcClient jdbcClient;

    /**
     * Создаёт сервис.
     * @param jdbcClient клиент для параметризованных SQL-запросов
     */
    public AuditLogService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * Возвращает страницу журнала с фильтрами по коду действия и типу записи.
     * @param action action
     * @param entityType entity type
     * @param page номер страницы с нуля
     * @param size размер страницы
     * @return страница журнала
     */
    @Transactional(readOnly = true)
    public AuditLogResponse.Page findAll(
            String action,
            String entityType,
            int page,
            int size
    ) {
        String normalizedAction = normalize(action);
        String normalizedEntity = normalize(entityType);
        long total = jdbcClient.sql("select count(*) from audit_log a " + FILTER)
                .param("action", normalizedAction)
                .param("entityType", normalizedEntity)
                .query(Long.class)
                .single();
        List<AuditLogResponse.Entry> entries = jdbcClient.sql("""
                        select a.id, a.related_user_id, u.email as related_user_email,
                               a.action, a.entity_type, a.entity_id,
                               a.details::text as details, a.created_at
                        from audit_log a
                        left join users u on u.id = a.related_user_id
                        """ + FILTER + """
                        order by a.created_at desc, a.id desc
                        limit :limit offset :offset
                        """)
                .param("action", normalizedAction)
                .param("entityType", normalizedEntity)
                .param("limit", size)
                .param("offset", (long) page * size)
                .query((rs, rowNum) -> new AuditLogResponse.Entry(
                        rs.getLong("id"),
                        rs.getObject("related_user_id", Long.class),
                        rs.getString("related_user_email"),
                        rs.getString("action"),
                        rs.getString("entity_type"),
                        rs.getObject("entity_id", Long.class),
                        rs.getString("details"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)
                ))
                .list();
        int totalPages = total == 0 ? 0 : (int) ((total + size - 1) / size);
        return new AuditLogResponse.Page(entries, page, size, total, totalPages);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toUpperCase();
    }
}
