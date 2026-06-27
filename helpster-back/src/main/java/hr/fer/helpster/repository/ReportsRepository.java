package hr.fer.helpster.repository;

import hr.fer.helpster.models.report.TicketRegisterEntry;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class ReportsRepository extends AbstractRepository {

    private static final String GET_TICKET_REGISTER = """
            SELECT
                t.id AS ticket_id,
                t.title AS title,
                t.created_at AS created_at,
                author.username AS author_username,
                agent.username AS agent_username,
                ts.name AS status_name,
                COALESCE(worklog.total_worklog_minutes, 0) AS total_worklog_minutes,
                t.modified_at AS modified_at
            FROM core.ticket t
            JOIN core.ticket_status ts ON ts.id = t.status_id
            LEFT JOIN core."user" author ON author.id = t.author_id
            LEFT JOIN core."user" agent ON agent.id = t.agent_id
            LEFT JOIN LATERAL (
                SELECT SUM(w.minutes)::BIGINT AS total_worklog_minutes
                FROM core.worklog w
                WHERE w.ticket_id = t.id
                  AND w.active = 1
            ) worklog ON TRUE
            WHERE t.project_id = :project_id
              AND t.active = 1
              AND t.created_at >= :start_date
              AND t.created_at <= :end_date
            ORDER BY t.created_at, t.id
            """;

    private static final String GET_TICKET_REGISTER_FIELD_VALUES = """
            SELECT
                t.id AS ticket_id,
                f.name AS field_name,
                fv.name AS field_value_name
            FROM core.ticket t
            JOIN core.ticket_x_field_value txfv
                ON txfv.ticket_id = t.id
               AND txfv.active = 1
            JOIN core.field_value fv
                ON fv.id = txfv.field_value_id
               AND fv.active = 1
            JOIN core.field f
                ON f.id = fv.field_id
               AND f.active = 1
            WHERE t.project_id = :project_id
              AND t.active = 1
              AND t.created_at >= :start_date
              AND t.created_at <= :end_date
            ORDER BY t.id, f.id
            """;

    public ReportsRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<TicketRegisterEntry> getTicketRegister(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_TICKET_REGISTER,
                params(projectId, startDate, endDate),
                (rs, _rowNum) -> mapTicketRegisterEntry(rs)
        );
    }

    public List<TicketRegisterFieldValueRow> getTicketRegisterFieldValues(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_TICKET_REGISTER_FIELD_VALUES,
                params(projectId, startDate, endDate),
                (rs, _rowNum) -> new TicketRegisterFieldValueRow(
                        rs.getLong("ticket_id"),
                        rs.getString("field_name"),
                        rs.getString("field_value_name")
                )
        );
    }

    private TicketRegisterEntry mapTicketRegisterEntry(ResultSet rs) throws SQLException {
        TicketRegisterEntry entry = new TicketRegisterEntry();
        entry.setTicketId(rs.getLong("ticket_id"));
        entry.setTitle(rs.getString("title"));
        entry.setCreatedAt(toDateTime(rs, "created_at"));
        entry.setAuthorUsername(rs.getString("author_username"));
        entry.setAgentUsername(rs.getString("agent_username"));
        entry.setStatusName(rs.getString("status_name"));
        entry.setTotalWorklogMinutes(rs.getLong("total_worklog_minutes"));
        entry.setModifiedAt(toDateTime(rs, "modified_at"));
        return entry;
    }

    private MapSqlParameterSource params(long projectId, OffsetDateTime startDate, OffsetDateTime endDate) {
        return new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("start_date", startDate)
                .addValue("end_date", endDate);
    }

    private OffsetDateTime toDateTime(ResultSet rs, String columnName) throws SQLException {
        Timestamp ts = rs.getTimestamp(columnName);
        if (ts == null) {
            return null;
        }
        return ts.toInstant().atOffset(ZoneOffset.UTC);
    }
}
