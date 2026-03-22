package hr.fer.helpster.repository;

import hr.fer.helpster.models.CreateTicketRequest;
import hr.fer.helpster.models.TicketResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@Repository
public class TicketRepository extends AbstractRepository {

    private static final String INSERT_TICKET = """
            INSERT INTO core.ticket(title, description, project_id, author_id, status, created_at, modified_at)
            VALUES (:title, :description, :project_id, :author_id, :status, NOW(), NOW())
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

    private static final String GET_TICKETS_FOR_PROJECTS = """
            SELECT
                t.id         AS id,
                t.title      AS title,
                p.short_name AS project_short_name,
                u.username   AS author_username,
                t.created_at AS created_at
            FROM core.ticket t
            JOIN core.project p ON p.id = t.project_id
            JOIN core."user" u ON u.id = t.author_id
            WHERE t.project_id IN (:project_ids)
            ORDER BY t.id DESC
            """;

    public TicketRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public long insertTicket(CreateTicketRequest request, long authorId, int status) {
        var params = new MapSqlParameterSource()
                .addValue("title", request.getTitle())
                .addValue("description", request.getDescription())
                .addValue("project_id", request.getProjectId())
                .addValue("author_id", authorId)
                .addValue("status", status);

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
     * Used to validate that selected field values belong to the selected project
     * and to detect duplicates per field.
     */
    public List<Map<String, Object>> getFieldValueToFieldIdForProject(long projectId, List<Long> fieldValueIds) {
        if (fieldValueIds == null || fieldValueIds.isEmpty())
            return List.of();
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("field_value_ids", fieldValueIds);
        return getNamedParameterJdbcTemplate().queryForList(GET_FIELD_VALUE_TO_FIELD_ID_FOR_PROJECT, params);
    }    public List<TicketResponse> getTicketsForProjects(List<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return List.of();
        }
        var params = new MapSqlParameterSource("project_ids", projectIds);
        return getNamedParameterJdbcTemplate().query(
                GET_TICKETS_FOR_PROJECTS,
                params,
                (rs, _rowNum) -> {
                    Timestamp ts = rs.getTimestamp("created_at");
                    String createdAt = ts == null ? "" : Instant.ofEpochMilli(ts.getTime()).toString();
                    return new TicketResponse()
                            .id(String.valueOf(rs.getLong("id")))
                            .title(rs.getString("title"))
                            .projectShortName(rs.getString("project_short_name"))
                            .authorUsername(rs.getString("author_username"))
                            .createdAt(createdAt);
                });
    }
}