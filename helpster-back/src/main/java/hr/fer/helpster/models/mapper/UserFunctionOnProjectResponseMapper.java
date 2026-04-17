package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.UserFunctionOnProjectResponse;

import java.sql.ResultSet;
import java.sql.SQLException;

public class UserFunctionOnProjectResponseMapper implements MyRowMapper<UserFunctionOnProjectResponse> {
    @Override
    public UserFunctionOnProjectResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new UserFunctionOnProjectResponse()
                .userId(rs.getLong("user_id"))
                .username(rs.getString("username"))
                .projectId(rs.getLong("project_id"))
                .projectShortName(rs.getString("project_short_name"))
                .userFunctionId(rs.getLong("user_function_id"))
                .userFunctionName(rs.getString("user_function_name"))
                .selected(rs.getInt("active") == 1)
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }
}
