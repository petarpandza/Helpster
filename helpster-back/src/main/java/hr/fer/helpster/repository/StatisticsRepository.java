package hr.fer.helpster.repository;

import hr.fer.helpster.models.AgentWorkloadEntry;
import hr.fer.helpster.models.FieldTicketDistribution;
import hr.fer.helpster.models.FieldValueTicketCount;
import hr.fer.helpster.models.TicketCreatorEntry;
import hr.fer.helpster.models.TicketStatusCount;
import hr.fer.helpster.models.TicketsCreatedDataPoint;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class StatisticsRepository extends AbstractRepository {

    private static final String GET_TICKET_STATUS_DISTRIBUTION = """
            SELECT
                ts.id   AS status_id,
                ts.name AS status_name,
                ts.icon AS status_icon,
                COUNT(t.id) AS ticket_count
            FROM core.ticket_status ts
            LEFT JOIN core.ticket t
                ON t.status_id = ts.id
               AND t.project_id = :project_id
               AND t.active = 1
               AND t.created_at >= :start_date
               AND t.created_at <= :end_date
               AND (:has_user_filter = FALSE OR t.author_id = :user_id OR t.agent_id = :user_id)
            GROUP BY ts.id, ts.name, ts.icon
            ORDER BY ts.id
            """;

    private static final String GET_TICKETS_CREATED_OVER_TIME = """
            WITH days AS (
                SELECT generate_series(
                    CAST(:start_date AS date),
                    CAST(:end_date AS date),
                    INTERVAL '1 day'
                )::date AS day
            )
            SELECT
                d.day AS date,
                COUNT(t.id) AS ticket_count
            FROM days d
            LEFT JOIN core.ticket t
                ON t.project_id = :project_id
               AND t.active = 1
               AND t.created_at >= :start_date
               AND t.created_at <= :end_date
               AND t.created_at::date = d.day
               AND (:has_user_filter = FALSE OR t.author_id = :user_id OR t.agent_id = :user_id)
            GROUP BY d.day
            ORDER BY d.day
            """;

    private static final String GET_TICKETS_BY_FIELD = """
            SELECT
                f.id AS field_id,
                f.name AS field_name,
                fv.id AS field_value_id,
                fv.name AS field_value_name,
                COUNT(DISTINCT t.id) AS ticket_count
            FROM core.field f
            JOIN core.field_value fv
                ON fv.field_id = f.id
               AND fv.active = 1
            LEFT JOIN core.ticket_x_field_value txfv
                ON txfv.field_value_id = fv.id
               AND txfv.active = 1
            LEFT JOIN core.ticket t
                ON t.id = txfv.ticket_id
               AND t.project_id = :project_id
               AND t.active = 1
               AND t.created_at >= :start_date
               AND t.created_at <= :end_date
               AND (:has_user_filter = FALSE OR t.author_id = :user_id OR t.agent_id = :user_id)
            WHERE f.project_id = :project_id
              AND f.active = 1
            GROUP BY f.id, f.name, fv.id, fv.name
            ORDER BY f.id, fv.id
            """;

    private static final String GET_AGENT_WORKLOAD = """
            SELECT
                u.id AS user_id,
                u.username AS username,
                SUM(w.minutes) AS total_minutes
            FROM core.worklog w
            JOIN core.ticket t ON t.id = w.ticket_id
            JOIN core."user" u ON u.id = w.user_id
            WHERE t.project_id = :project_id
              AND t.active = 1
              AND w.active = 1
              AND w.created_at >= :start_date
              AND w.created_at <= :end_date
              AND (:has_user_filter = FALSE OR w.user_id = :user_id)
            GROUP BY u.id, u.username
            HAVING SUM(w.minutes) <> 0
            ORDER BY total_minutes DESC, u.username
            """;

    private static final String GET_TOP_TICKET_CREATORS = """
            SELECT
                u.id AS user_id,
                u.username AS username,
                COUNT(t.id) AS ticket_count
            FROM core.ticket t
            JOIN core."user" u ON u.id = t.author_id
            WHERE t.project_id = :project_id
              AND t.active = 1
              AND t.created_at >= :start_date
              AND t.created_at <= :end_date
              AND (:has_user_filter = FALSE OR t.author_id = :user_id)
            GROUP BY u.id, u.username
            ORDER BY ticket_count DESC, u.username
            LIMIT 10
            """;

    public StatisticsRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<TicketStatusCount> getTicketStatusDistribution(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Long userId
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_TICKET_STATUS_DISTRIBUTION,
                params(projectId, startDate, endDate, userId),
                (rs, _rowNum) -> new TicketStatusCount()
                        .statusId(rs.getLong("status_id"))
                        .statusName(rs.getString("status_name"))
                        .statusIcon(rs.getString("status_icon"))
                        .ticketCount(rs.getLong("ticket_count"))
        );
    }

    public List<TicketsCreatedDataPoint> getTicketsCreatedOverTime(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Long userId
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_TICKETS_CREATED_OVER_TIME,
                params(projectId, startDate, endDate, userId),
                (rs, _rowNum) -> new TicketsCreatedDataPoint()
                        .date(rs.getObject("date", Date.class).toLocalDate())
                        .ticketCount(rs.getLong("ticket_count"))
        );
    }

    public List<FieldTicketDistribution> getTicketsByField(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Long userId
    ) {
        Map<Long, FieldTicketDistribution> fields = new LinkedHashMap<>();
        getNamedParameterJdbcTemplate().query(
                GET_TICKETS_BY_FIELD,
                params(projectId, startDate, endDate, userId),
                rs -> {
                    long fieldId = rs.getLong("field_id");
                    FieldTicketDistribution field = fields.computeIfAbsent(
                            fieldId,
                            id -> new FieldTicketDistribution()
                                    .fieldId(id)
                                    .fieldName(getNullableString(rs, "field_name"))
                                    .values(new ArrayList<>())
                    );
                    field.getValues().add(new FieldValueTicketCount()
                            .fieldValueId(rs.getLong("field_value_id"))
                            .fieldValueName(rs.getString("field_value_name"))
                            .ticketCount(rs.getLong("ticket_count")));
                }
        );
        return new ArrayList<>(fields.values());
    }

    public List<AgentWorkloadEntry> getAgentWorkload(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Long userId
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_AGENT_WORKLOAD,
                params(projectId, startDate, endDate, userId),
                (rs, _rowNum) -> new AgentWorkloadEntry()
                        .userId(rs.getLong("user_id"))
                        .username(rs.getString("username"))
                        .totalMinutes(rs.getLong("total_minutes"))
        );
    }

    public List<TicketCreatorEntry> getTopTicketCreators(
            long projectId,
            OffsetDateTime startDate,
            OffsetDateTime endDate,
            Long userId
    ) {
        return getNamedParameterJdbcTemplate().query(
                GET_TOP_TICKET_CREATORS,
                params(projectId, startDate, endDate, userId),
                (rs, _rowNum) -> new TicketCreatorEntry()
                        .userId(rs.getLong("user_id"))
                        .username(rs.getString("username"))
                        .ticketCount(rs.getLong("ticket_count"))
        );
    }

    private MapSqlParameterSource params(long projectId, OffsetDateTime startDate, OffsetDateTime endDate, Long userId) {
        return new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("start_date", startDate)
                .addValue("end_date", endDate)
                .addValue("has_user_filter", userId != null)
                .addValue("user_id", userId);
    }

    private String getNullableString(java.sql.ResultSet rs, String columnName) {
        try {
            return rs.getString(columnName);
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("Failed to read column " + columnName, e);
        }
    }
}
