package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.FieldValueResponse;

import java.sql.ResultSet;
import java.sql.SQLException;

public class FieldValueResponseMapper implements MyRowMapper<FieldValueResponse> {
    @Override
    public FieldValueResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new FieldValueResponse()
                .id(rs.getLong("id"))
                .fieldId(rs.getLong("field_id"))
                .name(rs.getString("name"))
                .projectShortName(rs.getString("project_short_name"))
                .fieldName(rs.getString("field_name"))
                .inUse(rs.getBoolean("in_use"))
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }
}
