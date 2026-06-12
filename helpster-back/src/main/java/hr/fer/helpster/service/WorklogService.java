package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.AddWorklogRequest;
import hr.fer.helpster.models.AddWorklogResponse;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.models.AuthUser;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.models.WorklogEntryResponse;
import hr.fer.helpster.models.WorklogResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.TicketRepository;
import hr.fer.helpster.repository.WorklogRepository;
import hr.fer.helpster.validator.TicketValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WorklogService extends AbstractService {

    private final WorklogRepository worklogRepository;
    private final TicketRepository ticketRepository;
    private final ArticleRepository articleRepository;
    private final UserService userService;

    public List<WorklogResponse> getWorklogByTicket(long ticketId) {
        if (ticketId <= 0)
            throw new IllegalArgumentException("Invalid ticket id.");
        getTicketOrThrow(ticketId);
        return worklogRepository.getWorklogByTicket(ticketId);
    }

    @Transactional
    public AddWorklogResponse addWorklog(AddWorklogRequest request) {
        TicketValidator.validateAddWorklog(request);

        TicketResponse ticket = getTicketOrThrow(request.getTicketId());
        if (ticket.getAgentId() == null) {
            throw new IllegalArgumentException("Ticket must be assigned before adding worklog.");
        }

        AuthUser currentUser = getAuthUser();
        boolean canAddWorklog = userService.hasFunctionOnProject(
                currentUser.getId(),
                HelpsterConstants.FUNCTION_ADD_WORKLOG,
                ticket.getProjectId()
        );
        if (!canAddWorklog) {
            throw new IllegalArgumentException("You do not have permission to add worklog on this project.");
        }

        int minutes = request.getMinutes();
        if (minutes < 0) {
            int currentUserMinutes = worklogRepository.getTotalMinutesByTicketAndUser(ticket.getId(), currentUser.getId());
            if (currentUserMinutes + minutes < 0) {
                throw new IllegalArgumentException("Cannot subtract more worklog than you have added on this ticket.");
            }
        }

        long worklogId = worklogRepository.insertWorklog(ticket.getId(), currentUser.getId(), minutes);
        WorklogEntryResponse worklog = worklogRepository.getWorklogEntryById(worklogId);

        long articleId = articleRepository.insertArticle(
                new ArticleRequest()
                        .title(buildArticleTitle(minutes))
                        .description(buildArticleDescription(minutes, request.getDescription()))
                        .ticketId(ticket.getId())
                        .articleTypeId(HelpsterConstants.ARTICLE_WORKLOG),
                currentUser.getId()
        );
        ArticleResponse article = articleRepository.getArticleById(articleId);
        ticketRepository.touchTicketModified(ticket.getId());

        return new AddWorklogResponse()
                .article(article)
                .worklog(worklog);
    }

    private TicketResponse getTicketOrThrow(long ticketId) {
        try {
            return ticketRepository.getTicketById(ticketId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Ticket not found.");
        }
    }

    private String buildArticleTitle(int minutes) {
        return minutes > 0
                ? "Worklog added: " + minutes + " min"
                : "Worklog subtracted: " + Math.abs(minutes) + " min";
    }

    private String buildArticleDescription(int minutes, String description) {
        String action = minutes > 0
                ? "Added " + minutes + " minutes."
                : "Subtracted " + Math.abs(minutes) + " minutes.";
        if (description == null || description.isBlank()) {
            return action;
        }
        return action + "\n\n" + description.trim();
    }
}
