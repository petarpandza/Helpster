package hr.fer.helpster.models.mapper;

import hr.fer.helpster.models.TicketResponse;

import java.sql.ResultSet;
import java.sql.SQLException;

public class TicketResponseMapper implements MyRowMapper<TicketResponse> {
    @Override
    public TicketResponse mapRow(ResultSet rs, int rowNum) throws SQLException {
        long clientId = rs.getLong("client_id");
        long agentId = rs.getLong("agent_id");

        return new TicketResponse()
                .id(rs.getLong("id"))
                .title(rs.getString("title"))
                .projectId(rs.getLong("project_id"))
                .projectShortName(rs.getString("project_short_name"))
                .clientId(clientId == 0 ? null : clientId)
                .clientUsername(rs.getString("client_username"))
                .agentId(agentId == 0 ? null : agentId)
                .agentUsername(rs.getString("agent_username"))
                .statusId(rs.getLong("status_id"))
                .status(rs.getString("status_name"))
                .statusIcon(rs.getString("status_icon"))
                .createdAt(toDateTime(rs, "created_at"))
                .modifiedAt(toDateTime(rs, "modified_at"));
    }
}
