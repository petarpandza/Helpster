package hr.fer.helpster.models.report;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.Map;

@Getter
@Setter
public class TicketRegisterEntry {

    private Long ticketId;
    private String title;
    private OffsetDateTime createdAt;
    private String authorUsername;
    private String agentUsername;
    private String statusName;
    private Map<String, String> fieldValuesByName;
    private Long totalWorklogMinutes;
    private OffsetDateTime modifiedAt;
}
