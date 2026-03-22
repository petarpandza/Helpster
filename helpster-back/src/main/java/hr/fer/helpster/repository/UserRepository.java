package hr.fer.helpster.repository;

import hr.fer.helpster.models.CreateUserRequest;
import hr.fer.helpster.models.UserResponse;
import hr.fer.helpster.models.mapper.UserResponseMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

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
                COALESCE(
                    array_agg(uxp.project_id) FILTER (WHERE uxp.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core."user" u
            LEFT JOIN core.user_x_project uxp ON uxp.user_id = u.id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name
            ORDER BY u.id
            """;

    private static final String GET_USER_BY_ID = """
            SELECT
                u.id         AS user_id,
                u.email      AS email,
                u.username   AS username,
                u.first_name AS first_name,
                u.last_name  AS last_name,
                COALESCE(
                    array_agg(uxp.project_id) FILTER (WHERE uxp.project_id IS NOT NULL),
                    '{}'::bigint[]
                ) AS project_ids
            FROM core."user" u
            LEFT JOIN core.user_x_project uxp ON uxp.user_id = u.id
            WHERE u.id = :user_id
            GROUP BY u.id, u.email, u.username, u.first_name, u.last_name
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

    public long insertUser(CreateUserRequest req) {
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
}
