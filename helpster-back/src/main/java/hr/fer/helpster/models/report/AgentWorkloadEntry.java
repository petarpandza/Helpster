package hr.fer.helpster.models.report;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AgentWorkloadEntry {

    private Long userId;
    private String username;
    private Long ticketsHandled;
    private Long totalWorklogMinutes;
    private Double avgMinutesPerTicket;
}
