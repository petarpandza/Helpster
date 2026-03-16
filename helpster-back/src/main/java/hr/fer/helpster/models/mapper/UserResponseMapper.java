package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.UserResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Objects;

public class UserResponseMapper implements RowMapper<UserResponse> {
    @Override
    public UserResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        Array arrObj = rs.getArray("project_ids");
        Long[] projectsIds;
        if (arrObj != null) {
            projectsIds = (Long[]) arrObj.getArray();
        } else {
            projectsIds = new Long[0];
        }
        return new UserResponse(
                rs.getLong("user_id"),
                rs.getString("email"),
                rs.getString("username"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                Arrays.stream(projectsIds).filter(Objects::nonNull).toList()
        );
    }

}


