package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.ProjectResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class ProjectResponseMapper implements RowMapper<ProjectResponse> {
    @Override
    public ProjectResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ProjectResponse()
                .id(rs.getLong("id"))
                .shortName(rs.getString("short_name"))
                .longName(rs.getString("long_name"))
                .fields(List.of());
    }
}
