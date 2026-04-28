package hr.fer.helpster.repository;

import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.models.mapper.TicketResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
public class TicketRepository extends AbstractRepository {
    private static final TicketResponseMapper TICKET_RESPONSE_MAPPER = new TicketResponseMapper();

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
            SET agent_id = :agent_id, modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String UPDATE_TICKET_STATUS = """
            UPDATE core.ticket
            SET status_id = :status_id, modified_at = NOW()
            WHERE id = :ticket_id
            """;

    private static final String GET_TICKETS_FOR_PROJECTS = """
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
            WHERE t.project_id IN (:project_ids)
            ORDER BY t.id DESC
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

    public List<TicketResponse> getTicketsForProjects(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return List.of();
        }
        var params = new MapSqlParameterSource("project_ids", projectIds);
        return getNamedParameterJdbcTemplate().query(
                GET_TICKETS_FOR_PROJECTS,
                params,
                TICKET_RESPONSE_MAPPER);
    }

    public TicketResponse getTicketById(long ticketId) {
        var params = new MapSqlParameterSource("ticket_id", ticketId);
        return getNamedParameterJdbcTemplate().queryForObject(GET_TICKET_BY_ID, params, TICKET_RESPONSE_MAPPER);
    }

    public void updateTicketAgent(long ticketId, long agentId) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("agent_id", agentId);
        getNamedParameterJdbcTemplate().update(UPDATE_TICKET_AGENT, params);
    }

    public void updateTicketStatus(long ticketId, long statusId) {
        var params = new MapSqlParameterSource()
                .addValue("ticket_id", ticketId)
                .addValue("status_id", statusId);
        getNamedParameterJdbcTemplate().update(UPDATE_TICKET_STATUS, params);
    }
}
