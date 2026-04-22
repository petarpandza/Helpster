package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.AnswerTemplateResponse;

import java.sql.ResultSet;
import java.sql.SQLException;

public class AnswerTemplateResponseMapper implements MyRowMapper<AnswerTemplateResponse> {

    @Override
    public AnswerTemplateResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        return new AnswerTemplateResponse()
                .id(rs.getLong("id"))
                .name(rs.getString("name"))
                .content(rs.getString("content"))
                .projectId(rs.getLong("project_id"))
                .active(rs.getObject("active", Integer.class))
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }
}
