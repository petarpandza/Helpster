package hr.fer.helpster.repository;

import hr.fer.helpster.models.WorklogEntryResponse;
import hr.fer.helpster.models.WorklogResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class WorklogRepository extends AbstractRepository {

    private static final String GET_WORKLOG_BY_TICKET = """
            SELECT
                u.id                AS user_id,
                u.username          AS username,
                SUM(w.minutes)      AS minutes,
                MIN(w.created_at)   AS created_at,
                MAX(w.modified_at)  AS modified_at
            FROM core.worklog w
            JOIN core."user" u ON u.id = w.user_id
            WHERE w.ticket_id = :ticket_id
              AND w.active = 1
            GROUP BY u.id, u.username
            ORDER BY u.username
            """;

    private static final String INSERT_WORKLOG = """
            INSERT INTO core.worklog(minutes, ticket_id, user_id)
            VALUES (:minutes, :ticket_id, :user_id)
            RETURNING id
            """;

    private static final String GET_WORKLOG_ENTRY_BY_ID = """
            SELECT
                w.id          AS id,
                w.ticket_id   AS ticket_id,
                u.id          AS user_id,
                u.username    AS username,
                w.minutes     AS minutes,
                w.created_at  AS created_at,
                w.modified_at AS modified_at
            FROM core.worklog w
            JOIN core."user" u ON u.id = w.user_id
            WHERE w.id = :id
            """;

    private static final String GET_TOTAL_MINUTES_BY_TICKET_AND_USER = """
            SELECT COALESCE(SUM(w.minutes), 0)
            FROM core.worklog w
            WHERE w.ticket_id = :ticket_id
              AND w.user_id = :user_id
              AND w.active = 1
            """;

    private static final String GET_TOTAL_MINUTES_BY_TICKET = """
            SELECT COALESCE(SUM(w.minutes), 0)
            FROM core.worklog w
            WHERE w.ticket_id = :ticket_id
              AND w.active = 1
            """;

    public WorklogRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<WorklogResponse> getWorklogByTicket(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        return getNamedParameterJdbcTemplate().query(
                GET_WORKLOG_BY_TICKET,
                params,
                (rs, _rowNum) -> new WorklogResponse()
                        .userId(rs.getLong("user_id"))
                        .username(rs.getString("username"))
                        .minutes(rs.getInt("minutes"))
                        .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                        .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at"))));
    }

    public long insertWorklog(long ticketId, long userId, int minutes) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("user_id", userId)
                .addValue("minutes", minutes);
        Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_WORKLOG, params, Long.class);
        if (id == null)
            throw new IllegalStateException("Failed to add worklog.");
        return id;
    }

    public WorklogEntryResponse getWorklogEntryById(long id) {
        var params = new MapSqlParameterSource("id", id);
        return getNamedParameterJdbcTemplate().queryForObject(
                GET_WORKLOG_ENTRY_BY_ID,
                params,
                (rs, _rowNum) -> new WorklogEntryResponse()
                        .id(rs.getLong("id"))
                        .ticketId(rs.getLong("ticket_id"))
                        .userId(rs.getLong("user_id"))
                        .username(rs.getString("username"))
                        .minutes(rs.getInt("minutes"))
                        .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                        .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at"))));
    }

    public int getTotalMinutesByTicketAndUser(long ticketId, long userId) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("user_id", userId);
        Integer minutes = getNamedParameterJdbcTemplate().queryForObject(
                GET_TOTAL_MINUTES_BY_TICKET_AND_USER,
                params,
                Integer.class);
        return minutes != null ? minutes : 0;
    }

    public int getTotalMinutesByTicket(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        Integer minutes = getNamedParameterJdbcTemplate().queryForObject(
                GET_TOTAL_MINUTES_BY_TICKET,
                params,
                Integer.class);
        return minutes != null ? minutes : 0;
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
    }
}
