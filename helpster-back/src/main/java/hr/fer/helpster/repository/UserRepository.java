package hr.fer.helpster.repository;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.UserFunctionOnProjectResponse;
import hr.fer.helpster.models.UserRequest;
import hr.fer.helpster.models.UserResponse;
import hr.fer.helpster.models.mapper.UserFunctionOnProjectResponseMapper;
import hr.fer.helpster.models.mapper.UserResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Repository
public class UserRepository extends AbstractRepository {

    private static final String EMAIL_EXISTS = """
            SELECT EXISTS(
              SELECT 1
              FROM core."user" u
              WHERE u.email = :email
            )
            """;

    private static final String USERNAME_EXISTS = """
            SELECT EXISTS(
              SELECT 1
              FROM core."user" u
              WHERE u.username = :username
            )
            """;

    private static final String INSERT_USER = """
            INSERT INTO core."user"(email, username, first_name, last_name)
            VALUES (:email, :username, :first_name, :last_name)
            RETURNING id
            """;

    private static final String GET_ALL_USERS = """
            SELECT
                u.id         AS user_id,
                u.email      AS email,
                u.username   AS username,
                u.first_name AS first_name,
                u.last_name  AS last_name,
                u.created_at AS created_at,
                u.modified_at AS modified_at,
                COALESCE(
                    array_agg(uxp.project_id) FILTER (WHERE uxp.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core."user" u
            LEFT JOIN core.user_x_project uxp ON uxp.user_id = u.id
            WHERE u.id <> :system_user_id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name, u.created_at, u.modified_at
            ORDER BY u.id
            """;

    private static final String GET_USER_BY_ID = """
            SELECT
                u.id         AS user_id,
                u.email      AS email,
                u.username   AS username,
                u.first_name AS first_name,
                u.last_name  AS last_name,
                u.created_at AS created_at,
                u.modified_at AS modified_at,
                COALESCE(
                    array_agg(uxp.project_id) FILTER (WHERE uxp.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core."user" u
            LEFT JOIN core.user_x_project uxp ON uxp.user_id = u.id
            WHERE u.id = :user_id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name, u.created_at, u.modified_at
            """;

    private static final String GET_EMAILS_BY_USER_IDS = """
            SELECT u.id AS user_id, u.email AS email
            FROM core."user" u
            WHERE u.id IN (:user_ids)
            """;

    private static final String DELETE_USER = """
            DELETE FROM core."user"
            WHERE id = :user_id
            """;

    private static final String GET_USER_ID_BY_EMAIL = """
            SELECT u.id
            FROM core."user" u
            WHERE u.email = :email
            """;

    private static final String GET_USER_ID_BY_USERNAME = """
            SELECT u.id
            FROM core."user" u
            WHERE u.username = :username
            ORDER BY u.id
            LIMIT 1
            """;

    private static final String GET_USERS_BY_PROJECT_ID = """
            SELECT
                u.id         AS user_id,
                u.email      AS email,
                u.username   AS username,
                u.first_name AS first_name,
                u.last_name  AS last_name,
                u.created_at AS created_at,
                u.modified_at AS modified_at,
                COALESCE(
                    array_agg(uxp2.project_id) FILTER (WHERE uxp2.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core.user_x_project uxp
            JOIN core."user" u ON u.id = uxp.user_id
            LEFT JOIN core.user_x_project uxp2 ON uxp2.user_id = u.id
            WHERE uxp.project_id = :project_id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name, u.created_at, u.modified_at
            ORDER BY u.id
            """;

    private static final String GET_USER_FUNCTIONS_FOR_USER = """
            SELECT
                ufop.user_id,
                u.username,
                ufop.project_id,
                p.short_name  AS project_short_name,
                ufop.user_function_id,
                uf.name       AS user_function_name,
                ufop.active,
                ufop.created_at,
                ufop.modified_at
            FROM core.user_function_on_project ufop
            JOIN core."user"       u  ON u.id  = ufop.user_id
            JOIN core.project      p  ON p.id  = ufop.project_id
            JOIN core.user_function uf ON uf.id = ufop.user_function_id
            WHERE ufop.user_id = :user_id
              AND ufop.active  = 1
            """;

    private static final String GET_USERS_FOR_PROJECT_BY_FUNCTION = """
            SELECT
                u.id         AS user_id,
                u.email      AS email,
                u.username   AS username,
                u.first_name AS first_name,
                u.last_name  AS last_name,
                u.created_at AS created_at,
                u.modified_at AS modified_at,
                COALESCE(
                    array_agg(DISTINCT uxp2.project_id) FILTER (WHERE uxp2.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core.user_x_project uxp
            JOIN core."user" u ON u.id = uxp.user_id
            JOIN core.user_function_on_project ufop
                ON ufop.user_id = u.id
               AND ufop.project_id = uxp.project_id
               AND ufop.user_function_id = :user_function_id
               AND ufop.active = 1
            LEFT JOIN core.user_x_project uxp2 ON uxp2.user_id = u.id
            WHERE uxp.project_id = :project_id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name, u.created_at, u.modified_at
            ORDER BY u.id
            """;

    private static final String GET_AUTO_ASSIGN_AGENTS_FOR_PROJECT = """
            SELECT u.id AS user_id, u.username AS username
            FROM core."user" u
            JOIN core.user_x_project uxp
                ON uxp.user_id = u.id
               AND uxp.project_id = :project_id
            JOIN core.user_function_on_project answer_fn
                ON answer_fn.user_id = u.id
               AND answer_fn.project_id = :project_id
               AND answer_fn.user_function_id = :answer_function_id
               AND answer_fn.active = 1
            JOIN core.user_function_on_project auto_assign_fn
                ON auto_assign_fn.user_id = u.id
               AND auto_assign_fn.project_id = :project_id
               AND auto_assign_fn.user_function_id = :auto_assign_function_id
               AND auto_assign_fn.active = 1
            WHERE u.active = 1
            ORDER BY u.id
            """;

    private static final String UPSERT_USER_FUNCTION_ON_PROJECT = """
            INSERT INTO core.user_function_on_project (project_id, user_function_id, user_id, active, created_at, modified_at)
            VALUES (:project_id, :user_function_id, :user_id, :active, NOW(), NOW())
            ON CONFLICT (project_id, user_function_id, user_id)
            DO UPDATE SET active = :active, modified_at = NOW()
            """;

    private static final String UPSERT_USER_ON_PROJECT = """
            INSERT INTO core.user_x_project (user_id, project_id, active, created_at, modified_at)
            VALUES (:user_id, :project_id, 1, NOW(), NOW())
            ON CONFLICT (user_id, project_id)
            DO UPDATE SET active = 1, modified_at = NOW()
            """;

    private static final String DELETE_USER_FROM_PROJECT = """
            DELETE FROM core.user_x_project
            WHERE user_id = :user_id
              AND project_id = :project_id
            """;

    public UserRepository(JdbcTemplate jdbcTemplate, NamedParameterJdbcTemplate namedParameterJdbcTemplate) {
        super(jdbcTemplate, namedParameterJdbcTemplate);
    }

    public boolean emailExists(String email) {
        var params = new MapSqlParameterSource("email", email);
        Boolean exists = getNamedParameterJdbcTemplate().queryForObject(EMAIL_EXISTS, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    public boolean usernameExists(String username) {
        var params = new MapSqlParameterSource("username", username);
        Boolean exists = getNamedParameterJdbcTemplate().queryForObject(USERNAME_EXISTS, params, Boolean.class);
        return Boolean.TRUE.equals(exists);
    }

    public long insertUser(UserRequest req) {
        var params = new MapSqlParameterSource()
                .addValue("email", req.getEmail())
                .addValue("username", req.getUsername())
                .addValue("first_name", req.getFirstName())
                .addValue("last_name", req.getLastName());

        Long id = getNamedParameterJdbcTemplate().queryForObject(INSERT_USER, params, Long.class);
        return Objects.requireNonNull(id);
    }

    public List<UserResponse> getAllUsers() {
        var params = new MapSqlParameterSource("system_user_id", HelpsterConstants.SYSTEM_USER_ID);
        return getNamedParameterJdbcTemplate().query(GET_ALL_USERS, params, new UserResponseMapper());
    }

    public List<UserResponse> getUsersByProjectId(long projectId) {
        var params = new MapSqlParameterSource("project_id", projectId);
        return getNamedParameterJdbcTemplate().query(GET_USERS_BY_PROJECT_ID, params, new UserResponseMapper());
    }

    public UserResponse getUserById(long userId) {
        var params = new MapSqlParameterSource("user_id", userId);
        return getNamedParameterJdbcTemplate().queryForObject(GET_USER_BY_ID, params, new UserResponseMapper());
    }

    public Map<Long, String> getEmailsByUserIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        var params = new MapSqlParameterSource("user_ids", userIds);
        Map<Long, String> emails = new LinkedHashMap<>();
        getNamedParameterJdbcTemplate().query(GET_EMAILS_BY_USER_IDS, params, (rs, _rowNum) -> {
            emails.put(rs.getLong("user_id"), rs.getString("email"));
            return null;
        });
        return emails;
    }

    public int deleteUser(long userId) {
        var params = new MapSqlParameterSource("user_id", userId);
        return getNamedParameterJdbcTemplate().update(DELETE_USER, params);
    }

    public Optional<Long> findUserIdByEmail(String email) {
        if (email == null || email.isBlank())
            return Optional.empty();
        var params = new MapSqlParameterSource("email", email);
        List<Long> ids = getNamedParameterJdbcTemplate().query(
                GET_USER_ID_BY_EMAIL,
                params,
                (rs, _rowNum) -> rs.getLong("id"));
        return ids.stream().findFirst();
    }

    public Optional<Long> findUserIdByUsername(String username) {
        if (username == null || username.isBlank())
            return Optional.empty();
        var params = new MapSqlParameterSource("username", username);
        List<Long> ids = getNamedParameterJdbcTemplate().query(
                GET_USER_ID_BY_USERNAME,
                params,
                (rs, _rowNum) -> rs.getLong("id"));
        return ids.stream().findFirst();
    }

    public List<UserFunctionOnProjectResponse> getUserFunctionsForUser(long userId) {
        var params = new MapSqlParameterSource("user_id", userId);
        return getNamedParameterJdbcTemplate().query(
                GET_USER_FUNCTIONS_FOR_USER,
                params,
                new UserFunctionOnProjectResponseMapper()
        );
    }

    public List<UserResponse> getAgentsForProject(long projectId) {
        Long agentFunctionId = HelpsterConstants.FUNCTION_ANSWER_TICKET;
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("user_function_id", agentFunctionId);
        return getNamedParameterJdbcTemplate().query(GET_USERS_FOR_PROJECT_BY_FUNCTION, params, new UserResponseMapper());
    }

    public List<UserResponse> getTicketCreatorsForProject(long projectId) {
        Long createTicketFunctionId = HelpsterConstants.FUNCTION_CREATE_TICKET;
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("user_function_id", createTicketFunctionId);
        return getNamedParameterJdbcTemplate().query(GET_USERS_FOR_PROJECT_BY_FUNCTION, params, new UserResponseMapper());
    }

    /**
     * Returns id -> username for active users on the project that have both the
     * answerTicket and autoAssignEnabled functions active on that project.
     */
    public Map<Long, String> getAutoAssignAgentsForProject(long projectId) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", projectId)
                .addValue("answer_function_id", HelpsterConstants.FUNCTION_ANSWER_TICKET)
                .addValue("auto_assign_function_id", HelpsterConstants.FUNCTION_AUTO_ASSIGN_ENABLED);

        Map<Long, String> agents = new LinkedHashMap<>();
        getNamedParameterJdbcTemplate().query(GET_AUTO_ASSIGN_AGENTS_FOR_PROJECT, params, (rs, _rowNum) -> {
            agents.put(rs.getLong("user_id"), rs.getString("username"));
            return null;
        });
        return agents;
    }

    public void upsertUserFunctionsOnProject(long userId, List<SqlParameterSource> batchParams) {
        getNamedParameterJdbcTemplate().batchUpdate(UPSERT_USER_FUNCTION_ON_PROJECT, batchParams.toArray(new SqlParameterSource[0]));
    }

    public void assignUserToProjects(long userId, Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return;
        }
        SqlParameterSource[] batchParams = projectIds.stream()
                .map(projectId -> new MapSqlParameterSource()
                        .addValue("user_id", userId)
                        .addValue("project_id", projectId))
                .toArray(SqlParameterSource[]::new);
        getNamedParameterJdbcTemplate().batchUpdate(UPSERT_USER_ON_PROJECT, batchParams);
    }

    public void unassignUserFromProjects(long userId, Collection<Long> projectIds) {
        if (projectIds == null || projectIds.isEmpty()) {
            return;
        }
        SqlParameterSource[] batchParams = projectIds.stream()
                .map(projectId -> new MapSqlParameterSource()
                        .addValue("user_id", userId)
                        .addValue("project_id", projectId))
                .toArray(SqlParameterSource[]::new);
        getNamedParameterJdbcTemplate().batchUpdate(DELETE_USER_FROM_PROJECT, batchParams);
    }
}
