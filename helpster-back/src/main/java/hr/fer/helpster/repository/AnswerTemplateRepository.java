package hr.fer.helpster.repository;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.AnswerTemplateRequest;
import hr.fer.helpster.models.AnswerTemplateResponse;
import hr.fer.helpster.models.mapper.AnswerTemplateResponseMapper;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Repository
public class AnswerTemplateRepository extends AbstractRepository {

    private static final String BASE_SELECT = """
            SELECT
                at.id          AS id,
                at.name        AS name,
                at.content     AS content,
                at.project_id  AS project_id,
                at.active      AS active,
                at.created_at  AS created_at,
                at.modified_at AS modified_at
            FROM core.answer_template at
            """;

    private static final String GET_TEMPLATES_FOR_PROJECT = BASE_SELECT + """
            WHERE at.project_id = :project_id
              AND at.active = :active_only
            ORDER BY at.id
            """;

    private static final String GET_TEMPLATES_FOR_PROJECT_ADMIN = BASE_SELECT + """
            WHERE at.project_id = :project_id
              AND at.active IN (:active_visible, :active_deactivated)
            ORDER BY at.id
            """;

    private static final String GET_BY_ID = BASE_SELECT + """
            WHERE at.id = :id
            """;

    private static final String INSERT = """
            INSERT INTO core.answer_template(name, content, project_id, active)
            VALUES (:name, :content, :project_id, :active)
            RETURNING id
            """;

    private static final String UPDATE = """
            UPDATE core.answer_template
            SET name = :name,
                content = :content,
                active = :active,
                modified_at = NOW()
            WHERE id = :id
            """;

    private static final String SOFT_DELETE = """
            UPDATE core.answer_template
            SET active = :deleted,
                modified_at = NOW()
            WHERE id = :id
              AND active <> :deleted
            """;

    private static final String TOGGLE_ACTIVE_STATUS = """
            UPDATE core.answer_template
            SET active = CASE
                    WHEN active = :active_live THEN :active_deactivated
                    WHEN active = :active_deactivated THEN :active_live
                END,
                modified_at = NOW()
            WHERE id = :id
              AND active IN (:active_live, :active_deactivated)
            """;

    private final AnswerTemplateResponseMapper rowMapper = new AnswerTemplateResponseMapper();

    public AnswerTemplateRepository(JdbcTemplate jdbcTemplate,
            NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public List<AnswerTemplateResponse> getTemplatesForProject(long projectId) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("active_only", HelpsterConstants.STATUS_ACTIVE);
        return getNamedParameterJdbcTemplate().query(GET_TEMPLATES_FOR_PROJECT, params, rowMapper);
    }

    public List<AnswerTemplateResponse> getTemplatesForProjectAdmin(long projectId) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("active_visible", HelpsterConstants.STATUS_ACTIVE)
                .addValue("active_deactivated", HelpsterConstants.STATUS_INACTIVE);
        return getNamedParameterJdbcTemplate().query(GET_TEMPLATES_FOR_PROJECT_ADMIN, params, rowMapper);
    }

    public Optional<AnswerTemplateResponse> findById(long id) {
        var params = new MapSqlParameterSource("id", id);
        try {
            return Optional.ofNullable(
                    getNamedParameterJdbcTemplate().queryForObject(GET_BY_ID, params, rowMapper));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    public AnswerTemplateResponse getById(long id) {
        return findById(id).orElseThrow(() -> new IllegalArgumentException("Answer template not found."));
    }

    public long insert(AnswerTemplateRequest request, int active) {
        var params = new MapSqlParameterSource()
                .addValue("name", request.getName())
                .addValue("content", request.getContent())
                .addValue("project_id", request.getProjectId())
                .addValue("active", active);
        Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT, params, Long.class);
        return Objects.requireNonNull(id);
    }

    public int update(long id, AnswerTemplateRequest request, int active) {
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("name", request.getName())
                .addValue("content", request.getContent())
                .addValue("project_id", request.getProjectId())
                .addValue("active", active);
        return getNamedParameterJdbcTemplate().update(UPDATE, params);
    }

    public int softDelete(long id) {
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("deleted", HelpsterConstants.STATUS_DELETED);
        return getNamedParameterJdbcTemplate().update(SOFT_DELETE, params);
    }

    public int toggleActiveStatus(long id) {
        var params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("active_live", HelpsterConstants.STATUS_ACTIVE)
                .addValue("active_deactivated", HelpsterConstants.STATUS_INACTIVE);
        return getNamedParameterJdbcTemplate().update(TOGGLE_ACTIVE_STATUS, params);
    }
}
