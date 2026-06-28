package rs.ac.uns.ftn.sitapp.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Query;
import rs.ac.uns.ftn.sitapp.dto.TopGroupAnalyticsResponse;
import rs.ac.uns.ftn.sitapp.dto.TopUserAnalyticsResponse;
import rs.ac.uns.ftn.sitapp.model.enums.AnalyticsGranularity;

@Repository
public class AdminAnalyticsRepository {

    @PersistenceContext
    private EntityManager entityManager;

    public long countRegisteredUsers(Instant from, Instant toExclusive) {
        return singleLongResult("""
                SELECT COUNT(*)
                FROM users
                WHERE created_at >= :from
                AND created_at < :toExclusive
                AND registration_status = 'APPROVED'
                """, from, toExclusive);
    }

    public long countActiveUsers(Instant from, Instant toExclusive) {
        return singleLongResult("""
                SELECT COUNT(DISTINCT user_id) FROM (
                    SELECT u.id AS user_id
                    FROM users u
                    WHERE u.last_active >= :from
                    AND u.last_active < :toExclusive
                    AND u.registration_status = 'APPROVED'
                    UNION
                    SELECT DISTINCT m.sender_id AS user_id
                    FROM messages m
                    WHERE m.created_at >= :from
                    AND m.created_at < :toExclusive
                    AND m.type IN ('TEXT', 'VOICE')
                ) active_users
                """, from, toExclusive);
    }

    public long countMessages(Instant from, Instant toExclusive) {
        return singleLongResult("""
                SELECT COUNT(*)
                FROM messages
                WHERE created_at >= :from
                AND created_at < :toExclusive
                AND type IN ('TEXT', 'VOICE')
                """, from, toExclusive);
    }

    public long countGroupsCreated(Instant from, Instant toExclusive) {
        return singleLongResult("""
                SELECT COUNT(*)
                FROM groups g
                JOIN conversations c ON c.id = g.conversation_id
                WHERE c.created_at >= :from
                AND c.created_at < :toExclusive
                """, from, toExclusive);
    }

    public Map<Instant, Long> registeredUsersByPeriod(
            Instant from,
            Instant toExclusive,
            AnalyticsGranularity granularity) {
        return bucketCounts("""
                SELECT date_trunc(:unit, created_at) AS period_start, COUNT(*)
                FROM users
                WHERE created_at >= :from
                AND created_at < :toExclusive
                AND registration_status = 'APPROVED'
                GROUP BY 1
                ORDER BY 1
                """, from, toExclusive, granularity);
    }

    public Map<Instant, Long> activeUsersByPeriod(
            Instant from,
            Instant toExclusive,
            AnalyticsGranularity granularity) {
        return bucketCounts("""
                SELECT period_start, COUNT(DISTINCT user_id) FROM (
                    SELECT date_trunc(:unit, u.last_active) AS period_start, u.id AS user_id
                    FROM users u
                    WHERE u.last_active >= :from
                    AND u.last_active < :toExclusive
                    AND u.registration_status = 'APPROVED'
                    UNION ALL
                    SELECT date_trunc(:unit, m.created_at) AS period_start, m.sender_id AS user_id
                    FROM messages m
                    WHERE m.created_at >= :from
                    AND m.created_at < :toExclusive
                    AND m.type IN ('TEXT', 'VOICE')
                ) active_users
                GROUP BY period_start
                ORDER BY period_start
                """, from, toExclusive, granularity);
    }

    public Map<Instant, Long> messagesByPeriod(
            Instant from,
            Instant toExclusive,
            AnalyticsGranularity granularity) {
        return bucketCounts("""
                SELECT date_trunc(:unit, created_at) AS period_start, COUNT(*)
                FROM messages
                WHERE created_at >= :from
                AND created_at < :toExclusive
                AND type IN ('TEXT', 'VOICE')
                GROUP BY 1
                ORDER BY 1
                """, from, toExclusive, granularity);
    }

    public Map<Instant, Long> groupsCreatedByPeriod(
            Instant from,
            Instant toExclusive,
            AnalyticsGranularity granularity) {
        return bucketCounts("""
                SELECT date_trunc(:unit, c.created_at) AS period_start, COUNT(*)
                FROM groups g
                JOIN conversations c ON c.id = g.conversation_id
                WHERE c.created_at >= :from
                AND c.created_at < :toExclusive
                GROUP BY 1
                ORDER BY 1
                """, from, toExclusive, granularity);
    }

    @SuppressWarnings("unchecked")
    public List<TopUserAnalyticsResponse> findTopUsers(Instant from, Instant toExclusive, int limit) {
        Query query = entityManager.createNativeQuery("""
                SELECT u.id, u.username, u.first_name, u.last_name, COUNT(m.id) AS message_count
                FROM messages m
                JOIN users u ON u.id = m.sender_id
                WHERE m.created_at >= :from
                AND m.created_at < :toExclusive
                AND m.type IN ('TEXT', 'VOICE')
                GROUP BY u.id, u.username, u.first_name, u.last_name
                ORDER BY message_count DESC, u.username ASC
                LIMIT :limit
                """);
        bindRange(query, from, toExclusive);
        query.setParameter("limit", limit);

        List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(row -> new TopUserAnalyticsResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (String) row[2],
                        (String) row[3],
                        ((Number) row[4]).longValue()))
                .toList();
    }

    @SuppressWarnings("unchecked")
    public List<TopGroupAnalyticsResponse> findTopGroups(Instant from, Instant toExclusive, int limit) {
        Query query = entityManager.createNativeQuery("""
                SELECT g.id, g.name, COUNT(m.id) AS message_count
                FROM messages m
                JOIN conversations c ON c.id = m.conversation_id
                JOIN groups g ON g.conversation_id = c.id
                WHERE m.created_at >= :from
                AND m.created_at < :toExclusive
                AND m.type IN ('TEXT', 'VOICE')
                GROUP BY g.id, g.name
                ORDER BY message_count DESC, g.name ASC
                LIMIT :limit
                """);
        bindRange(query, from, toExclusive);
        query.setParameter("limit", limit);

        List<Object[]> rows = query.getResultList();
        return rows.stream()
                .map(row -> new TopGroupAnalyticsResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue()))
                .toList();
    }

    private Map<Instant, Long> bucketCounts(
            String sql,
            Instant from,
            Instant toExclusive,
            AnalyticsGranularity granularity) {
        Query query = entityManager.createNativeQuery(sql);
        bindRange(query, from, toExclusive);
        query.setParameter("unit", dateTruncUnit(granularity));

        @SuppressWarnings("unchecked")
        List<Object[]> rows = query.getResultList();
        Map<Instant, Long> result = new HashMap<>();
        for (Object[] row : rows) {
            result.put(toInstant(row[0]), ((Number) row[1]).longValue());
        }
        return result;
    }

    private long singleLongResult(String sql, Instant from, Instant toExclusive) {
        Query query = entityManager.createNativeQuery(sql);
        bindRange(query, from, toExclusive);
        return ((Number) query.getSingleResult()).longValue();
    }

    private void bindRange(Query query, Instant from, Instant toExclusive) {
        query.setParameter("from", Timestamp.from(from));
        query.setParameter("toExclusive", Timestamp.from(toExclusive));
    }

    private String dateTruncUnit(AnalyticsGranularity granularity) {
        return switch (granularity) {
            case DAILY -> "day";
            case WEEKLY -> "week";
            case MONTHLY -> "month";
            case YEARLY -> "year";
        };
    }

    private Instant toInstant(Object value) {
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof Instant instant) {
            return instant;
        }
        throw new IllegalStateException("Unsupported timestamp type: " + value.getClass());
    }

}
