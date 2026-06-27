package hr.fer.helpster.models.report;

import hr.fer.helpster.models.TicketStatusCount;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
public class TicketRegisterReport {

    private Long projectId;
    private String projectShortName;
    private String projectLongName;
    private String scope;
    private OffsetDateTime startDate;
    private OffsetDateTime endDate;
    private OffsetDateTime generatedAt;
    private String generatedByUsername;
    private List<String> fieldColumns;
    private Long totalTickets;
    private Long totalWorklogMinutes;
    private List<TicketStatusCount> statuses;
    private List<TicketRegisterEntry> tickets;
}
