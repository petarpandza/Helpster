package hr.fer.helpster.repository;

import hr.fer.helpster.models.FieldValueResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.mapper.FieldValueResponseMapper;
import hr.fer.helpster.models.mapper.ProjectResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Repository
public class ProjectRepository extends AbstractRepository {

        private static final FieldValueResponseMapper FIELD_VALUE_RESPONSE_MAPPER = new FieldValueResponseMapper();

        private static final String GET_ALL_PROJECTS = """
                        SELECT *
                        FROM core.project
                        ORDER BY id
                        """;

        private static final String DELETE_PROJECT = """
                        DELETE FROM core.project
                        WHERE id = :id
                        """;

        private static final String INSERT_PROJECT = """
                        INSERT INTO core.project(short_name, long_name, auto_assign_enabled, auto_assign_delay_minutes, auto_close_delay_hours)
                        VALUES (:short_name, :long_name, :auto_assign_enabled, :auto_assign_delay_minutes, :auto_close_delay_hours)
                        RETURNING id
                        """;

        private static final String INSERT_FIELD = """
                        INSERT INTO core.field(name, project_id)
                        VALUES (:name, :project_id)
                        """;

        private static final String GET_PROJECT_FIELDS = """
                        SELECT
                            f.id,
                            f.name,
                            f.created_at,
                            f.modified_at,
                            EXISTS (
                                SELECT 1
                                FROM core.field_value fv
                                WHERE fv.field_id = f.id
                            ) AS has_values
                        FROM core.field f
                        WHERE f.project_id = :project_id
                        ORDER BY f.id
                        """;

        private static final String GET_FIELDS_FOR_PROJECTS = """
                        SELECT
                            f.project_id,
                            f.id,
                            f.name,
                            f.created_at,
                            f.modified_at,
                            EXISTS (
                                SELECT 1
                                FROM core.field_value fv
                                WHERE fv.field_id = f.id
                            ) AS has_values
                        FROM core.field f
                        WHERE f.project_id IN (:project_ids)
                        ORDER BY f.project_id, f.id
                        """;

        private static final String UPDATE_PROJECT = """
                        UPDATE core.project
                        SET short_name = :short_name,
                            long_name  = :long_name,
                            auto_assign_enabled = :auto_assign_enabled,
                            auto_assign_delay_minutes = :auto_assign_delay_minutes,
                            auto_close_delay_hours = :auto_close_delay_hours,
                            modified_at = NOW()
                        WHERE id = :id
                        """;

        private static final String UPDATE_FIELD_NAME = """
                        UPDATE core.field
                        SET name = :name,
                            modified_at = NOW()
                        WHERE id = :id
                        """;

        private static final String DELETE_FIELD = """
                        DELETE FROM core.field
                        WHERE id = :id
                        """;

        private static final String GET_PROJECTS_FOR_USER = """
                        SELECT *
                        FROM core.user_x_project uxp
                        JOIN core.project p ON p.id = uxp.project_id
                        WHERE uxp.user_id = :user_id
                        ORDER BY p.id
                        """;

        private static final String IS_USER_ALLOCATED_TO_PROJECT = """
                        SELECT EXISTS(
                            SELECT 1
                            FROM core.user_x_project uxp
                            WHERE uxp.user_id = :user_id
                              AND uxp.project_id = :project_id
                        )
                        """;

        private static final String GET_FIELD_VALUES = """
                        SELECT
                            fv.id          AS id,
                            fv.field_id    AS field_id,
                            fv.name        AS name,
                            p.short_name   AS project_short_name,
                            f.name         AS field_name,
                            fv.created_at  AS created_at,
                            fv.modified_at AS modified_at,
                            EXISTS (
                                SELECT 1
                                FROM core.ticket_x_field_value txfv
                                WHERE txfv.field_value_id = fv.id
                            ) AS in_use
                        FROM core.field_value fv
                        JOIN core.field f ON f.id = fv.field_id
                        JOIN core.project p ON p.id = f.project_id
                        WHERE (:project_id IS NULL OR p.id = :project_id)
                        ORDER BY fv.id
                        """;

        private static final String INSERT_FIELD_VALUE = """
                        INSERT INTO core.field_value(name, field_id)
                        VALUES (:name, :field_id)
                        RETURNING id
                        """;

        private static final String FIELD_VALUE_IN_USE = """
                        SELECT EXISTS(
                            SELECT 1
                            FROM core.ticket_x_field_value txfv
                            WHERE txfv.field_value_id = :id
                        )
                        """;

        private static final String DELETE_FIELD_VALUE = """
                        DELETE FROM core.field_value
                        WHERE id = :id
                        """;

        private static final String UPDATE_FIELD_VALUE_NAME = """
                        UPDATE core.field_value
                        SET name = :name,
                            modified_at = NOW()
                        WHERE id = :id
                        """;

        private static final String GET_FIELD_VALUE_BY_ID = """
                        SELECT
                            fv.id          AS id,
                            fv.field_id    AS field_id,
                            fv.name        AS name,
                            p.short_name   AS project_short_name,
                            f.name         AS field_name,
                            fv.created_at  AS created_at,
                            fv.modified_at AS modified_at,
                            EXISTS (
                                SELECT 1
                                FROM core.ticket_x_field_value txfv
                                WHERE txfv.field_value_id = fv.id
                            ) AS in_use
                        FROM core.field_value fv
                        JOIN core.field f ON f.id = fv.field_id
                        JOIN core.project p ON p.id = f.project_id
                        WHERE fv.id = :id
                        """;

        private static final String GET_PROJECT_BY_ID = """
                        SELECT id, short_name, long_name, auto_assign_enabled, auto_assign_delay_minutes, auto_close_delay_hours, created_at, modified_at
                        FROM core.project
                        WHERE id = :id
                        """;

        private static final String GET_AUTO_ASSIGN_PROJECTS = """
                        SELECT id, short_name, long_name, auto_assign_enabled, auto_assign_delay_minutes, auto_close_delay_hours, created_at, modified_at
                        FROM core.project
                        WHERE auto_assign_enabled = TRUE
                          AND auto_assign_delay_minutes IS NOT NULL
                        ORDER BY id
                        """;

        private static final String GET_AUTO_CLOSE_PROJECTS = """
                        SELECT id, short_name, long_name, auto_assign_enabled, auto_assign_delay_minutes, auto_close_delay_hours, created_at, modified_at
                        FROM core.project
                        WHERE auto_close_delay_hours IS NOT NULL
                          AND auto_close_delay_hours > 0
                        ORDER BY id
                        """;

        private static final String COUNT_PROJECTS_BY_IDS = """
                        SELECT COUNT(*)
                        FROM core.project
                        WHERE id IN (:project_ids)
                        """;

        public ProjectRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
                super(jdbcTemplate, namedParameterJdbcTemplate);
        }

        public List<ProjectResponse> getAllProjects() {
                return getNamedParameterJdbcTemplate().query(GET_ALL_PROJECTS, new ProjectResponseMapper());
        }

        public List<ProjectResponse> getAutoAssignProjects() {
                return getNamedParameterJdbcTemplate().query(GET_AUTO_ASSIGN_PROJECTS, new ProjectResponseMapper());
        }

        public List<ProjectResponse> getAutoCloseProjects() {
                return getNamedParameterJdbcTemplate().query(GET_AUTO_CLOSE_PROJECTS, new ProjectResponseMapper());
        }

        public ProjectResponse getProjectById(long projectId) {
                var params = new MapSqlParameterSource("id", projectId);
                return getNamedParameterJdbcTemplate().queryForObject(GET_PROJECT_BY_ID, params,
                                new ProjectResponseMapper());
        }

        public int deleteProject(long projectId) {
                return getNamedParameterJdbcTemplate().update(
                                DELETE_PROJECT,
                                new MapSqlParameterSource("id", projectId));
        }

        public long insertProject(String shortName, String longName, boolean autoAssignEnabled,
                        Integer autoAssignDelayMinutes, Integer autoCloseDelayHours) {
                var params = new MapSqlParameterSource()
                                .addValue("short_name", shortName)
                                .addValue("long_name", longName)
                                .addValue("auto_assign_enabled", autoAssignEnabled)
                                .addValue("auto_assign_delay_minutes", autoAssignDelayMinutes)
                                .addValue("auto_close_delay_hours", autoCloseDelayHours);
                Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_PROJECT, params, Long.class);
                return Objects.requireNonNull(id);
        }

        public void insertProjectField(long projectId, String fieldName) {
                var params = new MapSqlParameterSource()
                                .addValue("project_id", projectId)
                                .addValue("name", fieldName);
                getNamedParameterJdbcTemplate().update(INSERT_FIELD, params);
        }

        public List<ProjectFieldResponse> getProjectFields(long projectId) {
                var params = new MapSqlParameterSource("project_id", projectId);
                return getNamedParameterJdbcTemplate().query(
                                GET_PROJECT_FIELDS,
                                params,
                                (rs, _rowNum) -> new ProjectFieldResponse()
                                                .id(rs.getLong("id"))
                                                .name(rs.getString("name"))
                                                .hasValues(rs.getBoolean("has_values"))
                                                .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                                                .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at"))));
        }

        public Map<Long, List<ProjectFieldResponse>> getFieldsForProjects(List<Long> projectIds) {
                if (projectIds == null || projectIds.isEmpty()) {
                        return Map.of();
                }
                var params = new MapSqlParameterSource("project_ids", projectIds);
                List<Map<String, Object>> rows = getNamedParameterJdbcTemplate().queryForList(GET_FIELDS_FOR_PROJECTS,
                                params);

                Map<Long, List<ProjectFieldResponse>> result = new HashMap<>();
                for (Map<String, Object> r : rows) {
                        long projectId = ((Number) r.get("project_id")).longValue();
                        long fieldId = ((Number) r.get("id")).longValue();
                        String name = (String) r.get("name");
                        boolean hasValues = Boolean.TRUE.equals(r.get("has_values"));
                        OffsetDateTime createdAt = toOffsetDateTime((Timestamp) r.get("created_at"));
                        OffsetDateTime modifiedAt = toOffsetDateTime((Timestamp) r.get("modified_at"));
                        result.computeIfAbsent(projectId, _k -> new ArrayList<>())
                                        .add(new ProjectFieldResponse()
                                                        .id(fieldId).name(name).hasValues(hasValues)
                                                        .createdAt(createdAt).modifiedAt(modifiedAt));
                }
                return result;
        }

        public int updateProject(long projectId, String shortName, String longName, boolean autoAssignEnabled,
                        Integer autoAssignDelayMinutes, Integer autoCloseDelayHours) {
                var params = new MapSqlParameterSource()
                                .addValue("id", projectId)
                                .addValue("short_name", shortName)
                                .addValue("long_name", longName)
                                .addValue("auto_assign_enabled", autoAssignEnabled)
                                .addValue("auto_assign_delay_minutes", autoAssignDelayMinutes)
                                .addValue("auto_close_delay_hours", autoCloseDelayHours);
                return getNamedParameterJdbcTemplate().update(UPDATE_PROJECT, params);
        }

        public int updateFieldName(long fieldId, String name) {
                var params = new MapSqlParameterSource()
                                .addValue("id", fieldId)
                                .addValue("name", name);
                return getNamedParameterJdbcTemplate().update(UPDATE_FIELD_NAME, params);
        }

        public int deleteField(long fieldId) {
                return getNamedParameterJdbcTemplate().update(DELETE_FIELD, new MapSqlParameterSource("id", fieldId));
        }

        public List<ProjectResponse> getProjectsForUser(long userId) {
                var params = new MapSqlParameterSource("user_id", userId);
                return getNamedParameterJdbcTemplate().query(GET_PROJECTS_FOR_USER, params,
                                new ProjectResponseMapper());
        }

        public boolean isUserAllocatedToProject(long userId, long projectId) {
                var params = new MapSqlParameterSource()
                                .addValue("user_id", userId)
                                .addValue("project_id", projectId);
                Boolean exists = getNamedParameterJdbcTemplate().queryForObject(IS_USER_ALLOCATED_TO_PROJECT, params,
                                Boolean.class);
                return Boolean.TRUE.equals(exists);
        }

        public List<FieldValueResponse> getFieldValues(Long projectId) {
                var params = new MapSqlParameterSource("project_id", projectId);
                return getNamedParameterJdbcTemplate().query(
                                GET_FIELD_VALUES,
                                params,
                                FIELD_VALUE_RESPONSE_MAPPER);
        }

        public FieldValueResponse getFieldValueById(long id) {
                var params = new MapSqlParameterSource("id", id);
                return getNamedParameterJdbcTemplate().queryForObject(
                                GET_FIELD_VALUE_BY_ID,
                                params,
                                FIELD_VALUE_RESPONSE_MAPPER);
        }

        public long insertFieldValue(long fieldId, String name) {
                var params = new MapSqlParameterSource()
                                .addValue("field_id", fieldId)
                                .addValue("name", name);
                Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_FIELD_VALUE, params, Long.class);
                return Objects.requireNonNull(id);
        }

        public boolean fieldValueInUse(long fieldValueId) {
                var params = new MapSqlParameterSource("id", fieldValueId);
                Boolean exists = getNamedParameterJdbcTemplate().queryForObject(FIELD_VALUE_IN_USE, params,
                                Boolean.class);
                return Boolean.TRUE.equals(exists);
        }

        public int deleteFieldValue(long fieldValueId) {
                return getNamedParameterJdbcTemplate().update(DELETE_FIELD_VALUE,
                                new MapSqlParameterSource("id", fieldValueId));
        }

        public int updateFieldValueName(long fieldValueId, String name) {
                var params = new MapSqlParameterSource()
                                .addValue("id", fieldValueId)
                                .addValue("name", name);
                return getNamedParameterJdbcTemplate().update(UPDATE_FIELD_VALUE_NAME, params);
        }

        public void ensureAllProjectsExist(Collection<Long> projectIds) {
                if (projectIds == null || projectIds.isEmpty()) {
                        return;
                }
                Set<Long> distinctIds = new HashSet<>(projectIds);
                var params = new MapSqlParameterSource("project_ids", distinctIds);
                Integer count = getNamedParameterJdbcTemplate().queryForObject(
                                COUNT_PROJECTS_BY_IDS,
                                params,
                                Integer.class);
                if (!Objects.equals(count, distinctIds.size())) {
                        throw new IllegalArgumentException("One or more projects not found.");
                }
        }

        private OffsetDateTime toOffsetDateTime(Timestamp ts) {
                return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
        }
}
