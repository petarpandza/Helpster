package hr.fer.helpster.repository;

import hr.fer.helpster.models.AnswerTemplateResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class AnswerTemplateRepository extends AbstractRepository {

    private static final String GET_TEMPLATES_FOR_PROJECT = """
            SELECT
                at.id          AS id,
                at.name        AS name,
                at.content     AS content,
                at.project_id  AS project_id,
                at.created_at  AS created_at,
                at.modified_at AS modified_at
            FROM core.answer_template at
            WHERE at.project_id = :project_id
            ORDER BY at.id
            """;

    public AnswerTemplateRepository(JdbcTemplate jdbcTemplate,
            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<AnswerTemplateResponse> getTemplatesForProject(long projectId) {
        var params = new MapSqlParameterSource("project_id", projectId);
        return getNamedParameterJdbcTemplate().query(
                GET_TEMPLATES_FOR_PROJECT,
                params,
                (rs, _rowNum) -> new AnswerTemplateResponse()
                        .id(rs.getLong("id"))
                        .name(rs.getString("name"))
                        .content(rs.getString("content"))
                        .projectId(rs.getLong("project_id"))
                        .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                        .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at"))));
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
    }
}
