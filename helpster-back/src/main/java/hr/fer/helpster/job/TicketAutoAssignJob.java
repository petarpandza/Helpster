package hr.fer.helpster.job;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import hr.fer.helpster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Periodically assigns stale unassigned tickets to eligible agents on projects
 * that have automatic assignment enabled. Tickets are assigned to the agent
 * with the fewest open tickets at that moment.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class TicketAutoAssignJob {

    /** Tickets in these statuses are never auto-assigned and don't count towards agent load. */
    private static final List<Long> EXCLUDED_STATUS_IDS = List.of(
            HelpsterConstants.STATUS_CANCELLED,
            HelpsterConstants.STATUS_CLOSED
    );

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final ArticleRepository articleRepository;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelay = 60_000)
    public void autoAssignTickets() {
        log.info("Auto-assigning tickets job started");
        List<ProjectResponse> projects;
        try {
            projects = projectRepository.getAutoAssignProjects();
        } catch (Exception e) {
            log.error("Auto-assign job failed to load projects: {}", e.getMessage(), e);
            return;
        }

        for (ProjectResponse project : projects) {
            try {
                // Each project runs in its own transaction so a failure on one
                // project doesn't roll back assignments made for the others.
                transactionTemplate.executeWithoutResult(_status -> processProject(project));
            } catch (Exception e) {
                log.error("Auto-assign failed for project {}: {}", project.getId(), e.getMessage(), e);
            }
        }
    }

    private void processProject(ProjectResponse project) {
        long projectId = project.getId();
        Integer delayMinutes = project.getAutoAssignDelayMinutes();
        if (delayMinutes == null || delayMinutes <= 0) {
            return;
        }

        List<Map<String, Object>> tickets = ticketRepository.getUnassignedTicketsOlderThan(
                projectId, delayMinutes, EXCLUDED_STATUS_IDS);
        if (tickets.isEmpty()) {
            return;
        }

        Map<Long, String> agents = userRepository.getAutoAssignAgentsForProject(projectId);
        if (agents.isEmpty()) {
            log.warn("Auto-assign skipped for project {}: no eligible agents.", projectId);
            return;
        }

        Map<Long, Long> ticketCounts = new HashMap<>(ticketRepository.getOpenTicketCountsByAgent(
                projectId, new ArrayList<>(agents.keySet()), EXCLUDED_STATUS_IDS));
        agents.keySet().forEach(agentId -> ticketCounts.putIfAbsent(agentId, 0L));

        for (Map<String, Object> ticket : tickets) {
            long ticketId = ((Number) ticket.get("id")).longValue();
            long statusId = ((Number) ticket.get("status_id")).longValue();

            long agentId = ticketCounts.entrySet().stream()
                    .min(Comparator
                            .comparingLong(Map.Entry<Long, Long>::getValue)
                            .thenComparingLong(Map.Entry::getKey))
                    .orElseThrow()
                    .getKey();

            assignTicket(ticketId, statusId, agentId, agents.get(agentId));
            ticketCounts.merge(agentId, 1L, Long::sum);

            log.info("Auto-assigned ticket {} on project {} to agent {}.", ticketId, projectId, agentId);
        }
    }

    private void assignTicket(long ticketId, long statusId, long agentId, String agentUsername) {
        ticketRepository.updateTicketAgent(ticketId, agentId, HelpsterConstants.SYSTEM_USER_ID);

        if (statusId == HelpsterConstants.STATUS_NEW_TICKET) {
            ticketRepository.updateTicketStatus(ticketId, HelpsterConstants.STATUS_IN_ANALYSIS);
        }

        ArticleRequest articleRequest = new ArticleRequest()
                .title("Agent Change")
                .description("Agent automatically assigned: " + agentUsername
                        + "\n\nThe ticket was assigned by the system.")
                .ticketId(ticketId)
                .articleTypeId(HelpsterConstants.ARTICLE_AGENT_CHANGE);
        articleRepository.insertArticle(articleRequest, HelpsterConstants.SYSTEM_USER_ID);
    }
}
