package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.models.TicketResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.TicketRepository;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static hr.fer.helpster.constant.HelpsterConstants.AGENT_ONLY_ARTICLE_TYPES;
import static hr.fer.helpster.constant.HelpsterConstants.DRAFT_ARTICLE_TYPES;

@Service
@AllArgsConstructor
public class ArticleService extends AbstractService {

    private final ArticleRepository articleRepository;
    private final TicketRepository ticketRepository;
    private final UserService userService;

    public List<ArticleResponse> getArticlesForTicket(long ticketId) {
        if (ticketId <= 0)
            throw new IllegalArgumentException("Invalid ticket id.");

        TicketResponse ticket;
        try {
            ticket = ticketRepository.getTicketById(ticketId);
        } catch (Exception e) {
            throw new IllegalArgumentException("Ticket not found.");
        }

        List<ArticleResponse> articles = articleRepository.getArticlesForTicket(ticketId);

        long userId = getAuthUser().getId();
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
            return article.getCreatorId() == userId;
        }
        if (article.getArticleTypeId() == HelpsterConstants.ARTICLE_WORKLOG) {
            return canAnswer || canAddWorklog;
        }
        return canAnswer || !AGENT_ONLY_ARTICLE_TYPES.contains(article.getArticleTypeId());
    }

    public ArticleResponse createArticle(ArticleRequest request) {
        long creatorId = getAuthUser().getId();
        long id = articleRepository.insertArticle(request, creatorId);
        return articleRepository.getArticleById(id);
    }

    public ArticleResponse editArticle(ArticleRequest request) {
        int updated = articleRepository.updateArticle(request.getId(), request);
        if (updated == 0)
            throw new IllegalArgumentException("Article not found.");
        return articleRepository.getArticleById(request.getId());
    }

    public void deleteArticle(long id) {
        if (id <= 0)
            throw new IllegalArgumentException("Invalid article id.");
        int deleted = articleRepository.deleteArticle(id);
        if (deleted == 0)
            throw new IllegalArgumentException("Article not found.");
    }
}
