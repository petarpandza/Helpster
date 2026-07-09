package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.ProjectResponse;
import org.springframework.jdbc.core.RowMapper;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

public class ProjectResponseMapper implements MyRowMapper<ProjectResponse> {
    @Override
    public ProjectResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new ProjectResponse()
                .id(rs.getLong("id"))
                .shortName(rs.getString("short_name"))
                .longName(rs.getString("long_name"))
                .autoAssignEnabled(rs.getBoolean("auto_assign_enabled"))
                .autoAssignDelayMinutes(rs.getObject("auto_assign_delay_minutes", Integer.class))
                .autoCloseDelayHours(rs.getObject("auto_close_delay_hours", Integer.class))
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }
}
