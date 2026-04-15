package hr.fer.helpster.repository;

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
                w.id          AS id,
                u.id          AS user_id,
                u.username    AS username,
                w.minutes     AS minutes,
                w.created_at  AS created_at,
                w.modified_at AS modified_at
            FROM core.worklog w
            LEFT JOIN core."user" u ON u.id = w.id
            WHERE w.ticket_id = :ticket_id
            ORDER BY w.id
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

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
    }
}
