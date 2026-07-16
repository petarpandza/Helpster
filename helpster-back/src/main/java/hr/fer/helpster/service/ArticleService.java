package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.TicketRepository;
import lombok.AllArgsConstructor;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static hr.fer.helpster.constant.HelpsterConstants.AGENT_ONLY_ARTICLE_TYPES;
import static hr.fer.helpster.constant.HelpsterConstants.DRAFT_ARTICLE_TYPES;

@Service
@AllArgsConstructor
public class ArticleService extends AbstractService {

    private final ArticleRepository articleRepository;
    private final TicketRepository ticketRepository;
    private final ProjectRepository projectRepository;
    private final UserService userService;

    private static final Set<Long> USER_CREATABLE_ARTICLE_TYPES = Set.of(
            HelpsterConstants.ARTICLE_INTERNAL_NOTE,
            HelpsterConstants.ARTICLE_PUBLIC_NOTE,
            HelpsterConstants.ARTICLE_ANSWER_DRAFT,
            HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT
    );

    private static final Set<Long> USER_EDITABLE_ARTICLE_TYPES = Set.of(
            HelpsterConstants.ARTICLE_INTERNAL_NOTE,
            HelpsterConstants.ARTICLE_PUBLIC_NOTE,
            HelpsterConstants.ARTICLE_ANSWER_DRAFT,
            HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT
    );

    public List<ArticleResponse> getArticlesForTicket(long ticketId) {
        if (ticketId <= 0)
            throw new IllegalArgumentException("Invalid ticket id.");

        TicketResponse ticket = getTicketOrThrow(ticketId);
        long userId = getAuthUser().getId();
        ensureCurrentUserAllocatedToProject(userId, ticket.getProjectId());
        ensureFunction(
                userId,
                ticket.getProjectId(),
                HelpsterConstants.FUNCTION_TICKET_OVERVIEW,
                "You do not have permission to view ticket articles on this project."
        );

        List<ArticleResponse> articles = articleRepository.getArticlesForTicket(ticketId);

        boolean canAnswer = userService.hasFunctionOnProject(
                userId,
                HelpsterConstants.FUNCTION_ANSWER_TICKET,
                ticket.getProjectId()
        );
        boolean canAddWorklog = userService.hasFunctionOnProject(
                userId,
                HelpsterConstants.FUNCTION_ADD_WORKLOG,
                ticket.getProjectId()
        );

        return articles.stream()
                .filter(article -> isVisibleToUser(article, userId, canAnswer, canAddWorklog))
                .toList();
    }

    private static boolean isVisibleToUser(
            ArticleResponse article,
            long userId,
            boolean canAnswer,
            boolean canAddWorklog
    ) {
        if (DRAFT_ARTICLE_TYPES.contains(article.getArticleTypeId())) {
            return article.getCreatorId() != null && article.getCreatorId() == userId;
        }
        if (article.getArticleTypeId() == HelpsterConstants.ARTICLE_WORKLOG) {
            return canAnswer || canAddWorklog;
        }
        return canAnswer || !AGENT_ONLY_ARTICLE_TYPES.contains(article.getArticleTypeId());
    }

    @Transactional
    public ArticleResponse createArticle(ArticleRequest request) {
        long creatorId = getAuthUser().getId();
        TicketResponse ticket = getTicketOrThrow(request.getTicketId());
        validateCreateRequest(request, creatorId, ticket);

        long id = articleRepository.insertArticle(request, creatorId);
        return articleRepository.getArticleById(id);
    }

    @Transactional
    public ArticleResponse editArticle(ArticleRequest request) {
        long currentUserId = getAuthUser().getId();
        ArticleResponse existing = getArticleOrThrow(request.getId());
        TicketResponse ticket = getTicketOrThrow(existing.getTicketId());
        validateEditRequest(request, existing, currentUserId, ticket);

        int updated = articleRepository.updateArticle(request.getId(), request);
        if (updated == 0)
            throw new IllegalArgumentException("Article not found.");
        return articleRepository.getArticleById(request.getId());
    }

    @Transactional
    public void deleteArticle(long id) {
        if (id <= 0)
            throw new IllegalArgumentException("Invalid article id.");

        long currentUserId = getAuthUser().getId();
        ArticleResponse existing = getArticleOrThrow(id);
        TicketResponse ticket = getTicketOrThrow(existing.getTicketId());
        validateDeleteRequest(existing, currentUserId, ticket);

        int deleted = articleRepository.deleteArticle(id);
        if (deleted == 0)
            throw new IllegalArgumentException("Article not found.");
    }

    private void validateCreateRequest(ArticleRequest request, long currentUserId, TicketResponse ticket) {
        long projectId = ticket.getProjectId();
        ensureCurrentUserAllocatedToProject(currentUserId, projectId);

        Long articleTypeId = request.getArticleTypeId();
        if (!USER_CREATABLE_ARTICLE_TYPES.contains(articleTypeId)) {
            throw new IllegalArgumentException("This article type cannot be created directly.");
        }
        if (!isNoteType(articleTypeId)) {
            ensureTicketMutable(ticket);
        }

        validateArticleBody(request);
        ensureWorkflowPermission(articleTypeId, currentUserId, ticket);
        ensureNoOpenDraftForUser(articleTypeId, currentUserId, ticket.getId());
    }

    private void validateEditRequest(
            ArticleRequest request,
            ArticleResponse existing,
            long currentUserId,
            TicketResponse ticket
    ) {
        long projectId = ticket.getProjectId();
        ensureCurrentUserAllocatedToProject(currentUserId, projectId);
        ensureTicketMutable(ticket);

        if (!USER_EDITABLE_ARTICLE_TYPES.contains(existing.getArticleTypeId())) {
            throw new IllegalArgumentException("This article type cannot be edited directly.");
        }
        ensureCreator(existing, currentUserId);
        validateArticleBody(request);
        ensureWorkflowPermission(existing.getArticleTypeId(), currentUserId, ticket);
    }

    private void validateDeleteRequest(ArticleResponse existing, long currentUserId, TicketResponse ticket) {
        ensureCurrentUserAllocatedToProject(currentUserId, ticket.getProjectId());

        if (!USER_EDITABLE_ARTICLE_TYPES.contains(existing.getArticleTypeId())) {
            throw new IllegalArgumentException("This article type cannot be deleted directly.");
        }
        ensureCreator(existing, currentUserId);
        ensureWorkflowPermission(existing.getArticleTypeId(), currentUserId, ticket);
    }

    private void validateArticleBody(ArticleRequest request) {
        if (request.getDescription() != null && request.getDescription().length() > 10000) {
            throw new IllegalArgumentException("description must be at most 10000 characters.");
        }
        if (isNoteType(request.getArticleTypeId())
                && (request.getDescription() == null || request.getDescription().isBlank())) {
            throw new IllegalArgumentException("description is required for notes.");
        }
    }

    private void ensureWorkflowPermission(long articleTypeId, long currentUserId, TicketResponse ticket) {
        if (articleTypeId == HelpsterConstants.ARTICLE_ANSWER_DRAFT) {
            ensureFunction(
                    currentUserId,
                    ticket.getProjectId(),
                    HelpsterConstants.FUNCTION_ANSWER_TICKET,
                    "You do not have permission to create answer drafts on this project."
            );
            if (ticket.getAgentId() == null || !ticket.getAgentId().equals(currentUserId)) {
                throw new AccessDeniedException("Only the assigned agent can manage answer drafts.");
            }
            return;
        }

        if (articleTypeId == HelpsterConstants.ARTICLE_ADDITIONAL_INFO_DRAFT) {
            ensureFunction(
                    currentUserId,
                    ticket.getProjectId(),
                    HelpsterConstants.FUNCTION_SUPPLEMENT_TICKET,
                    "You do not have permission to create supplement drafts on this project."
            );
            if (ticket.getClientId() == null || !ticket.getClientId().equals(currentUserId)) {
                throw new AccessDeniedException("Only the ticket author can manage supplement drafts.");
            }
            return;
        }

        if (isNoteType(articleTypeId)) {
            boolean canAddNote = userService.hasFunctionOnProject(
                    currentUserId,
                    HelpsterConstants.FUNCTION_ADD_NOTE,
                    ticket.getProjectId()
            );
            if (!canAddNote) {
                throw new AccessDeniedException("You do not have permission to add notes on this project.");
            }
        }
    }

    private void ensureNoOpenDraftForUser(long articleTypeId, long currentUserId, long ticketId) {
        if (!DRAFT_ARTICLE_TYPES.contains(articleTypeId)) {
            return;
        }

        boolean draftExists = articleRepository.getArticlesForTicket(ticketId).stream()
                .anyMatch(article -> article.getArticleTypeId() == articleTypeId
                        && article.getCreatorId() != null
                        && article.getCreatorId() == currentUserId);
        if (draftExists) {
            throw new IllegalArgumentException("A draft of this type already exists for this ticket.");
        }
    }

    private void ensureCurrentUserAllocatedToProject(long userId, long projectId) {
        if (!projectRepository.isUserAllocatedToProject(userId, projectId)) {
            throw new AccessDeniedException("User is not allocated to this project.");
        }
    }

    private void ensureFunction(long userId, long projectId, long functionId, String message) {
        boolean hasFunction = userService.hasFunctionOnProject(userId, functionId, projectId);
        if (!hasFunction) {
            throw new AccessDeniedException(message);
        }
    }

    private void ensureTicketMutable(TicketResponse ticket) {
        long statusId = ticket.getStatusId();
        if (statusId == HelpsterConstants.STATUS_CLOSED || statusId == HelpsterConstants.STATUS_CANCELLED) {
            throw new IllegalArgumentException("Articles cannot be changed on a closed or cancelled ticket.");
        }
    }

    private void ensureCreator(ArticleResponse article, long currentUserId) {
        if (article.getCreatorId() == null || article.getCreatorId() != currentUserId) {
            throw new AccessDeniedException("Only the article creator can change this article.");
        }
    }

    private boolean isNoteType(Long articleTypeId) {
        return articleTypeId != null
                && (articleTypeId == HelpsterConstants.ARTICLE_INTERNAL_NOTE
                || articleTypeId == HelpsterConstants.ARTICLE_PUBLIC_NOTE);
    }

    private TicketResponse getTicketOrThrow(long ticketId) {
        try {
            return ticketRepository.getTicketById(ticketId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Ticket not found.");
        }
    }

    private ArticleResponse getArticleOrThrow(long articleId) {
        try {
            return articleRepository.getArticleById(articleId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("Article not found.");
        }
    }
}
