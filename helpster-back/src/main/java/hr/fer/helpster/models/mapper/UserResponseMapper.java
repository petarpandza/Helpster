package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.UserResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Objects;

public class UserResponseMapper implements MyRowMapper<UserResponse> {
    @Override
    public UserResponse mapRow(ResultSet rs, int rowNum) throws SQLException {

        return new UserResponse()
                .id(rs.getLong("user_id"))
                .email(rs.getString("email"))
                .username(rs.getString("username"))
                .firstName(rs.getString("first_name"))
                .lastName(rs.getString("last_name"))
                .projectsIds(toLongList(rs, "project_ids"))
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }

}
