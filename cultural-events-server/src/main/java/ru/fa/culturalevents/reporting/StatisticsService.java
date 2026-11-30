package ru.fa.culturalevents.reporting;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Расчёт агрегированных показателей SQL-запросами к PostgreSQL. */
@Service
public class StatisticsService {

    private final JdbcClient jdbcClient;

    /**
     * Создаёт сервис.
     * @param jdbcClient клиент для SQL-запросов
     */
    public StatisticsService(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    /**
     * Считает пользователей, роли, статусы мероприятий, активные регистрации, популярные мероприятия и среднее время ожидания сеанса.
     * @return сводная статистика
     */
    @Transactional(readOnly = true)
    public StatisticsResponse.Admin adminStatistics() {
        return new StatisticsResponse.Admin(
                scalar("select count(*) from users"),
                scalar("select count(*) from users where enabled"),
                grouped("""
                        select r.code as label, count(u.id) as total
                        from roles r left join users u on u.role_id = r.id
                        group by r.code order by r.code
                        """),
                scalar("select count(*) from events"),
                grouped("""
                        select status as label, count(*) as total
                        from events group by status order by status
                        """),
                scalar("select count(*) from registrations where status = 'ACTIVE'"),
                jdbcClient.sql("""
                        select round(avg(extract(epoch from (s.starts_at - r.registered_at)) / 60))::bigint
                        from registrations r join event_sessions s on s.id = r.session_id
                        where r.status = 'ACTIVE' and r.registered_at <= s.starts_at
                        having count(*) > 0
                        """).query(Long.class).optional().orElse(null),
                popularEvents(null)
        );
    }

    /**
     * Считает показатели по мероприятиям организатора.
     * @param organizerId идентификатор организатора
     * @return статистика организатора
     */
    @Transactional(readOnly = true)
    public StatisticsResponse.Organizer organizerStatistics(Long organizerId) {
        return new StatisticsResponse.Organizer(
                jdbcClient.sql("select count(*) from events where organizer_id = :organizerId")
                        .param("organizerId", organizerId).query(Long.class).single(),
                groupedForOrganizer(organizerId),
                jdbcClient.sql("""
                                select count(r.id)
                                from registrations r
                                join event_sessions s on s.id = r.session_id
                                join events e on e.id = s.event_id
                                where e.organizer_id = :organizerId and r.status = 'ACTIVE'
                                """)
                        .param("organizerId", organizerId).query(Long.class).single(),
                popularEvents(organizerId)
        );
    }

    private long scalar(String sql) {
        return jdbcClient.sql(sql).query(Long.class).single();
    }

    private Map<String, Long> grouped(String sql) {
        Map<String, Long> result = new LinkedHashMap<>();
        jdbcClient.sql(sql).query((rs, rowNum) -> {
            result.put(rs.getString("label"), rs.getLong("total"));
            return rowNum;
        }).list();
        return result;
    }

    private Map<String, Long> groupedForOrganizer(Long organizerId) {
        Map<String, Long> result = new LinkedHashMap<>();
        jdbcClient.sql("""
                        select status as label, count(*) as total
                        from events where organizer_id = :organizerId
                        group by status order by status
                        """)
                .param("organizerId", organizerId)
                .query((rs, rowNum) -> {
                    result.put(rs.getString("label"), rs.getLong("total"));
                    return rowNum;
                }).list();
        return result;
    }

    private List<StatisticsResponse.PopularEvent> popularEvents(Long organizerId) {
        // Only published events can collect registrations, so drafts would always rank with zero.
        String organizerCondition = organizerId == null
                ? "where e.status = 'PUBLISHED'"
                : "where e.status = 'PUBLISHED' and e.organizer_id = :organizerId";
        var statement = jdbcClient.sql("""
                select e.id, e.title,
                       count(r.id) filter (where r.status = 'ACTIVE') as registrations
                from events e
                left join event_sessions s on s.event_id = e.id
                left join registrations r on r.session_id = s.id
                %s
                group by e.id, e.title
                order by registrations desc, e.title asc
                limit 5
                """.formatted(organizerCondition));
        if (organizerId != null) {
            statement = statement.param("organizerId", organizerId);
        }
        return statement.query((rs, rowNum) -> new StatisticsResponse.PopularEvent(
                rs.getLong("id"), rs.getString("title"), rs.getLong("registrations")
        )).list();
    }
}
