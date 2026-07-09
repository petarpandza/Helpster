package hr.fer.helpster.job;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

/**
 * Periodically closes answered tickets on projects that have automatic close
 * enabled once the configured delay has elapsed since the answer.
 */
@Log4j2
@Component
@RequiredArgsConstructor
public class TicketAutoCloseJob {

    private final ProjectRepository projectRepository;
    private final TicketRepository ticketRepository;
    private final ArticleRepository articleRepository;
    private final TransactionTemplate transactionTemplate;

    @Scheduled(fixedDelay = 60_000)
    public void autoCloseTickets() {
        log.info("Auto-close tickets job started");
        List<ProjectResponse> projects;
        try {
            projects = projectRepository.getAutoCloseProjects();
        } catch (Exception e) {
            log.error("Auto-close job failed to load projects: {}", e.getMessage(), e);
            return;
        }

        for (ProjectResponse project : projects) {
            try {
                transactionTemplate.executeWithoutResult(_status -> processProject(project));
            } catch (Exception e) {
                log.error("Auto-close failed for project {}: {}", project.getId(), e.getMessage(), e);
            }
        }
    }

    private void processProject(ProjectResponse project) {
        long projectId = project.getId();
        Integer delayHours = project.getAutoCloseDelayHours();
        if (delayHours == null || delayHours <= 0) {
            return;
        }

        List<Long> ticketIds = ticketRepository.getAnsweredTicketsReadyToClose(projectId, delayHours);
        if (ticketIds.isEmpty()) {
            return;
        }

        for (long ticketId : ticketIds) {
            closeTicket(ticketId);
            log.info("Auto-closed ticket {} on project {}.", ticketId, projectId);
        }
    }

    private void closeTicket(long ticketId) {
        ticketRepository.updateTicketStatus(ticketId, HelpsterConstants.STATUS_CLOSED);

        ArticleRequest articleRequest = new ArticleRequest()
                .title("Information change")
                .description("Status: Answered → Closed"
                        + "\n\nThe ticket was automatically closed by the system.")
                .ticketId(ticketId)
                .articleTypeId(HelpsterConstants.ARTICLE_INFORMATION_CHANGE);
        articleRepository.insertArticle(articleRequest, HelpsterConstants.SYSTEM_USER_ID);
    }
}
