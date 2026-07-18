package hr.fer.helpster.models.report;

import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;
import java.util.List;

@Getter
@Setter
public class AgentWorkloadReport {

    private Long projectId;
    private String projectShortName;
    private String projectLongName;
    private OffsetDateTime startDate;
    private OffsetDateTime endDate;
    private OffsetDateTime generatedAt;
    private String generatedByUsername;
    private Long totalAgents;
    private Long totalTicketsHandled;
    private Long totalWorklogMinutes;
    private List<AgentWorkloadEntry> agents;
    private List<AgentWorkloadStatusCount> statusBreakdown;
}
