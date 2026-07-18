package hr.fer.helpster.models.report;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AgentWorkloadStatusCount {

    private Long userId;
    private String username;
    private String statusName;
    private Long ticketCount;
}
