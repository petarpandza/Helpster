package hr.fer.helpster.repository;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.FieldValueResponse;
import hr.fer.helpster.models.TicketPageResult;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.models.TicketSort;
import hr.fer.helpster.models.mapper.FieldValueResponseMapper;
import hr.fer.helpster.models.mapper.TicketResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository
public class TicketRepository extends AbstractRepository {
    private static final TicketResponseMapper TICKET_RESPONSE_MAPPER = new TicketResponseMapper();
    private static final FieldValueResponseMapper FIELD_VALUE_RESPONSE_MAPPER = new FieldValueResponseMapper();

    private static final String INSERT_TICKET = """
            INSERT INTO core.ticket(title, description, project_id, author_id, status_id)
            VALUES (:title, :description, :project_id, :author_id, :status_id)
            RETURNING id
            """;

    private static final String INSERT_TICKET_FIELD_VALUE = """
            INSERT INTO core.ticket_x_field_value(ticket_id, field_value_id)
            VALUES (:ticket_id, :field_value_id)
            """;

    private static final String GET_FIELD_VALUE_TO_FIELD_ID_FOR_PROJECT = """
            SELECT fv.id AS field_value_id, fv.field_id AS field_id
            FROM core.field_value fv
            JOIN core.field f ON f.id = fv.field_id
            WHERE fv.id IN (:field_value_ids)
              AND f.project_id = :project_id
            """;

    private static final String GET_TICKET_BY_ID = """
            SELECT
                t.id           AS id,
                t.title        AS title,
                p.id           AS project_id,
                p.short_name   AS project_short_name,
                t.author_id    AS client_id,
                u.username     AS client_username,
                t.agent_id     AS agent_id,
                a.username     AS agent_username,
                ts.id          AS status_id,
                ts.name        AS status_name,
                ts.icon        AS status_icon,
                t.created_at   AS created_at,
                t.modified_at  AS modified_at
            FROM core.ticket t
            JOIN core.project p ON p.id = t.project_id
            LEFT JOIN core."user" u ON u.id = t.author_id
            LEFT JOIN core."user" a ON a.id = t.agent_id
            JOIN core.ticket_status ts ON ts.id = t.status_id
            WHERE t.id = :ticket_id
            """;

    private static final String UPDATE_TICKET_AGENT = """
            UPDATE core.ticket
            SET agent_id = :agent_id,
                first_responder_id = COALESCE(first_responder_id, :first_responder_id),
                first_response_date = COALESCE(first_response_date, NOW()),
                modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String UPDATE_TICKET_STATUS = """
            UPDATE core.ticket
            SET status_id = :status_id, modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String UPDATE_TICKET_ANSWER_DATE = """
            UPDATE core.ticket
            SET answer_date = NOW(), modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String TOUCH_TICKET_MODIFIED = """
            UPDATE core.ticket
            SET modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String GET_TICKET_FIELD_VALUE_IDS = """
            SELECT txfv.field_value_id AS field_value_id
            FROM core.ticket_x_field_value txfv
            WHERE txfv.ticket_id = :ticket_id
              AND txfv.active = 1
            ORDER BY txfv.field_value_id
            """;

    private static final String DELETE_TICKET_FIELD_VALUES = """
            DELETE FROM core.ticket_x_field_value
            WHERE ticket_id = :ticket_id
            """;

    private static final String GET_FIELD_VALUES_FOR_TICKETS = """
            SELECT
                txfv.ticket_id AS ticket_id,
                fv.id          AS id,
                fv.field_id    AS field_id,
                fv.name        AS name,
                p.short_name   AS project_short_name,
                f.name         AS field_name,
                fv.created_at  AS created_at,
                fv.modified_at AS modified_at,
                TRUE           AS in_use
            FROM core.ticket_x_field_value txfv
            JOIN core.field_value fv ON fv.id = txfv.field_value_id
            JOIN core.field f ON f.id = fv.field_id
            JOIN core.project p ON p.id = f.project_id
            WHERE txfv.ticket_id IN (:ticket_ids)
              AND txfv.active = 1
            ORDER BY txfv.ticket_id, f.id
            """;

    private static final String GET_UNASSIGNED_TICKETS_OLDER_THAN = """
            SELECT t.id AS id, t.status_id AS status_id
            FROM core.ticket t
            WHERE t.project_id = :project_id
              AND t.agent_id IS NULL
              AND t.created_at <= NOW() - (:delay_minutes * INTERVAL '1 minute')
            ORDER BY t.created_at, t.id
            """;

    private static final String GET_ANSWERED_TICKETS_READY_TO_CLOSE = """
            SELECT t.id AS id
            FROM core.ticket t
            WHERE t.project_id = :project_id
              AND t.status_id = :status_id
              AND t.answer_date IS NOT NULL
              AND t.answer_date <= NOW() - (:delay_hours * INTERVAL '1 hour')
            ORDER BY t.answer_date, t.id
            """;

    private static final String GET_OPEN_TICKET_COUNTS_BY_AGENT = """
            SELECT t.agent_id AS agent_id, COUNT(*) AS ticket_count
            FROM core.ticket t
            WHERE t.project_id = :project_id
              AND t.agent_id IN (:agent_ids)
            GROUP BY t.agent_id
            """;

    private static final String TICKET_SELECT_COLUMNS = """
            SELECT
                t.id           AS id,
                t.title        AS title,
                p.id           AS project_id,
                p.short_name   AS project_short_name,
                t.author_id    AS client_id,
                u.username     AS client_username,
                t.agent_id     AS agent_id,
                a.username     AS agent_username,
                ts.id          AS status_id,
                ts.name        AS status_name,
                ts.icon        AS status_icon,
                t.created_at   AS created_at,
                t.modified_at  AS modified_at
            """;

    private static final String TICKET_FROM_JOINS = """
            FROM core.ticket t
            JOIN core.project p ON p.id = t.project_id
            LEFT JOIN core."user" u ON u.id = t.author_id
            LEFT JOIN core."user" a ON a.id = t.agent_id
            JOIN core.ticket_status ts ON ts.id = t.status_id
            """;

    public TicketRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public long insertTicket(CreateTicketRequest request, long authorId, long statusId) {
        var params = new MapSqlParameterSource()
                .addValue("title", request.getTitle())
                .addValue("description", request.getDescription())
                .addValue("project_id", request.getProjectId())
                .addValue("author_id", authorId)
                .addValue("status_id", statusId);

        Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_TICKET, params, Long.class);
        if (id == null)
            throw new IllegalStateException("Failed to create ticket.");
        return id;
    }

    public void insertTicketFieldValues(long ticketId, List<Long> fieldValueIds) {
        if (fieldValueIds == null || fieldValueIds.isEmpty())
            return;
        MapSqlParameterSource[] batch = fieldValueIds.stream()
                .map(id -> new MapSqlParameterSource()
                        .addValue("ticket_id", ticketId)
                        .addValue("field_value_id", id))
                .toArray(MapSqlParameterSource[]::new);
        getNamedParameterJdbcTemplate().batchUpdate(INSERT_TICKET_FIELD_VALUE, batch);
    }

    /**
     * Returns rows of {field_value_id, field_id} for a given project, limited to
     * the provided ids.
     */
    public List<Map<String, Object>> getFieldValueToFieldIdForProject(long projectId, List<Long> fieldValueIds) {
        if (fieldValueIds == null || fieldValueIds.isEmpty())
            return List.of();
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("field_value_ids", fieldValueIds);
        return getNamedParameterJdbcTemplate().queryForList(GET_FIELD_VALUE_TO_FIELD_ID_FOR_PROJECT, params);
    }

    public TicketPageResult getTickets(
            long projectId,
            int offset,
            int limit,
            TicketSort sort,
            String search,
            List<Long> statusIds,
            OffsetDateTime createdAtStart,
            OffsetDateTime createdAtEnd,
            List<Long> clientIds,
            List<Long> agentIds
    ) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("offset", offset)
                .addValue("limit", limit);

        StringBuilder whereClause = new StringBuilder(" WHERE t.project_id = :project_id ");
        if (search != null && !search.isBlank()) {
            whereClause.append(" AND t.title ILIKE :search ");
            params.addValue("search", "%" + search.trim() + "%");
        }
        if (statusIds != null && !statusIds.isEmpty()) {
            whereClause.append(" AND t.status_id IN (:status_ids) ");
            params.addValue("status_ids", statusIds);
        }
        if (createdAtStart != null) {
            whereClause.append(" AND t.created_at >= :created_at_start ");
            params.addValue("created_at_start", createdAtStart);
        }
        if (createdAtEnd != null) {
            whereClause.append(" AND t.created_at <= :created_at_end ");
            params.addValue("created_at_end", createdAtEnd);
        }
        if (clientIds != null && !clientIds.isEmpty()) {
            whereClause.append(" AND t.author_id IN (:client_ids) ");
            params.addValue("client_ids", clientIds);
        }
        if (agentIds != null && !agentIds.isEmpty()) {
            whereClause.append(" AND t.agent_id IN (:agent_ids) ");
            params.addValue("agent_ids", agentIds);
        }

        String countSql = "SELECT COUNT(*) " + TICKET_FROM_JOINS + whereClause;
        Long totalCount = getNamedParameterJdbcTemplate().queryForObject(countSql, params, Long.class);
        if (totalCount == null) {
            totalCount = 0L;
        }

        String orderBy = buildOrderBy(sort);
        String selectSql = TICKET_SELECT_COLUMNS + TICKET_FROM_JOINS + whereClause
                + " ORDER BY " + orderBy + " OFFSET :offset LIMIT :limit";

        List<TicketResponse> tickets = getNamedParameterJdbcTemplate().query(
                selectSql,
                params,
                TICKET_RESPONSE_MAPPER);

        return new TicketPageResult(tickets, totalCount);
    }

    private String buildOrderBy(TicketSort sort) {
        String column = resolveSortColumn(sort);
        String direction = resolveSortDirection(sort);
        return "CASE WHEN t.status_id = 1 THEN 0 ELSE 1 END, "
                + column + " " + direction + ", t.id DESC";
    }

    private String resolveSortColumn(TicketSort sort) {
        if (sort == null || sort.getField() == null) {
            return "t.created_at";
        }

        return switch (sort.getField()) {
            case ID -> "t.id";
            case TITLE -> "t.title";
            case CREATED_AT -> "t.created_at";
            case MODIFIED_AT -> "t.modified_at";
            case STATUS -> "ts.name";
            case PROJECT_SHORT_NAME -> "p.short_name";
            case CLIENT_USERNAME -> "u.username";
        };
    }

    private String resolveSortDirection(TicketSort sort) {
        if (sort != null && sort.getDirection() == TicketSort.DirectionEnum.ASC) {
            return "ASC";
        }
        return "DESC";
    }

    public TicketResponse getTicketById(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        return getNamedParameterJdbcTemplate().queryForObject(GET_TICKET_BY_ID, params, TICKET_RESPONSE_MAPPER);
    }

    /**
     * Assigns an agent and, on the first assignment only, records who performed
     * the assignment ({@code firstResponderId}) and when ({@code first_response_date}).
     */
    public void updateTicketAgent(long ticketId, long agentId, long firstResponderId) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("agent_id", agentId)
                .addValue("first_responder_id", firstResponderId);
        getNamedParameterJdbcTemplate().update(UPDATE_TICKET_AGENT, params);
    }

    public void updateTicketStatus(long ticketId, long statusId) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("status_id", statusId);
        getNamedParameterJdbcTemplate().update(UPDATE_TICKET_STATUS, params);
    }

    public void updateTicketAnswerDate(long ticketId) {
        getNamedParameterJdbcTemplate().update(
                UPDATE_TICKET_ANSWER_DATE,
                new MapSqlParameterSource("ticket_id", ticketId));
    }

    public List<Long> getTicketFieldValueIds(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        return getNamedParameterJdbcTemplate().query(
                GET_TICKET_FIELD_VALUE_IDS,
                params,
                (rs, _rowNum) -> rs.getLong("field_value_id"));
    }

    public void replaceTicketFieldValues(long ticketId, List<Long> fieldValueIds) {
        var deleteParams = new MapSqlParameterSource("ticket_id", ticketId);
        getNamedParameterJdbcTemplate().update(DELETE_TICKET_FIELD_VALUES, deleteParams);
        insertTicketFieldValues(ticketId, fieldValueIds);
        touchTicketModified(ticketId);
    }

    public void touchTicketModified(long ticketId) {
        getNamedParameterJdbcTemplate().update(
                TOUCH_TICKET_MODIFIED,
                new MapSqlParameterSource("ticket_id", ticketId));
    }

    /**
     * Returns rows of {id, status_id} for unassigned tickets on the project that
     * were created at least {@code delayMinutes} minutes ago, excluding the given statuses.
     */
    public List<Map<String, Object>> getUnassignedTicketsOlderThan(
            long projectId,
            int delayMinutes,
            List<Long> excludedStatusIds
    ) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("delay_minutes", delayMinutes);
        return getNamedParameterJdbcTemplate().queryForList(GET_UNASSIGNED_TICKETS_OLDER_THAN, params);
    }

    /**
     * Returns ticket ids for answered tickets on the project whose answer date is at
     * least {@code delayHours} hours ago.
     */
    public List<Long> getAnsweredTicketsReadyToClose(long projectId, int delayHours) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("status_id", HelpsterConstants.STATUS_ANSWERED)
                .addValue("delay_hours", delayHours);
        return getNamedParameterJdbcTemplate().query(
                GET_ANSWERED_TICKETS_READY_TO_CLOSE,
                params,
                (rs, _rowNum) -> rs.getLong("id"));
    }

    public Map<Long, Long> getOpenTicketCountsByAgent(
            long projectId,
            List<Long> agentIds,
            List<Long> excludedStatusIds
    ) {
        if (agentIds == null || agentIds.isEmpty()) {
            return Map.of();
        }
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("agent_ids", agentIds);

        Map<Long, Long> counts = new HashMap<>();
        getNamedParameterJdbcTemplate().query(GET_OPEN_TICKET_COUNTS_BY_AGENT, params, (rs, _rowNum) -> {
            counts.put(rs.getLong("agent_id"), rs.getLong("ticket_count"));
            return null;
        });
        return counts;
    }

    public Map<Long, List<FieldValueResponse>> getFieldValuesForTickets(List<Long> ticketIds) {
        if (ticketIds == null || ticketIds.isEmpty()) {
            return Map.of();
        }
        var params = new MapSqlParameterSource("ticket_ids", ticketIds);
        Map<Long, List<FieldValueResponse>> result = new HashMap<>();
        getNamedParameterJdbcTemplate().query(GET_FIELD_VALUES_FOR_TICKETS, params, (rs, _rowNum) -> {
            long ticketId = rs.getLong("ticket_id");
            result.computeIfAbsent(ticketId, _id -> new ArrayList<>())
                    .add(FIELD_VALUE_RESPONSE_MAPPER.mapRow(rs, _rowNum));
            return null;
        });
        return result;
    }
}
