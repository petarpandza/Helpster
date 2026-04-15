package hr.fer.helpster.repository;

import hr.fer.helpster.models.UserRequest;
import hr.fer.helpster.models.UserResponse;
import hr.fer.helpster.models.UserFunctionOnProjectResponse;
import hr.fer.helpster.models.UserFunctionOnProjectRequest;
import hr.fer.helpster.models.mapper.UserResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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

    private static final String GET_ALL_USER_FUNCTIONS_ON_PROJECTS = """
            SELECT
                ufop.user_id          AS user_id,
                u.username            AS username,
                ufop.project_id       AS project_id,
                p.short_name          AS project_short_name,
                ufop.user_function_id AS user_function_id,
                uf.name               AS user_function_name,
                ufop.created_at       AS created_at,
                ufop.modified_at      AS modified_at
            FROM core.user_function_on_project ufop
            JOIN core."user" u ON u.id = ufop.user_id
            JOIN core.project p ON p.id = ufop.project_id
            JOIN core.user_function uf ON uf.id = ufop.user_function_id
            ORDER BY ufop.project_id, ufop.user_id
            """;

    private static final String DELETE_ALL_USER_FUNCTIONS_ON_PROJECTS = """
            DELETE FROM core.user_function_on_project
            """;

    private static final String INSERT_USER_FUNCTION_ON_PROJECT = """
            INSERT INTO core.user_function_on_project(project_id, user_function_id, user_id)
            VALUES (:project_id, :user_function_id, :user_id)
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
        return getJdbcTemplate().query(GET_ALL_USERS, new UserResponseMapper());
    }

    public UserResponse getUserById(long userId) {
        var params = new MapSqlParameterSource("user_id", userId);
        return getNamedParameterJdbcTemplate().queryForObject(GET_USER_BY_ID, params, new UserResponseMapper());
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

    public List<UserFunctionOnProjectResponse> getAllUserFunctionsOnProjects() {
        return getJdbcTemplate().query(
                GET_ALL_USER_FUNCTIONS_ON_PROJECTS,
                (rs, _rowNum) -> new UserFunctionOnProjectResponse()
                        .userId(rs.getLong("user_id"))
                        .username(rs.getString("username"))
                        .projectId(rs.getLong("project_id"))
                        .projectShortName(rs.getString("project_short_name"))
                        .userFunctionId(rs.getLong("user_function_id"))
                        .userFunctionName(rs.getString("user_function_name"))
                        .createdAt(toOffsetDateTime(rs.getTimestamp("created_at")))
                        .modifiedAt(toOffsetDateTime(rs.getTimestamp("modified_at"))));
    }

    public void deleteAllUserFunctionsOnProjects() {
        getJdbcTemplate().update(DELETE_ALL_USER_FUNCTIONS_ON_PROJECTS);
    }

    public void insertUserFunctionOnProject(UserFunctionOnProjectRequest req) {
        var params = new MapSqlParameterSource()
                .addValue("project_id", req.getProjectId())
                .addValue("user_function_id", req.getUserFunctionId())
                .addValue("user_id", req.getUserId());
        getNamedParameterJdbcTemplate().update(INSERT_USER_FUNCTION_ON_PROJECT, params);
    }

    private OffsetDateTime toOffsetDateTime(Timestamp ts) {
        return ts != null ? ts.toInstant().atOffset(ZoneOffset.UTC) : null;
    }
}
