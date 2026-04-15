package hr.fer.helpster.service;

import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.repository.ArticleRepository;
import hr.fer.helpster.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ArticleService extends AbstractService {

    private final ArticleRepository articleRepository;
    private final UserRepository userRepository;

    public ArticleService(ArticleRepository articleRepository, UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.userRepository = userRepository;
    }

    public List<ArticleResponse> getArticlesForTicket(long ticketId) {
        if (ticketId <= 0)
            throw new IllegalArgumentException("Invalid ticket id.");
        return articleRepository.getArticlesForTicket(ticketId);
    }

    public ArticleResponse createArticle(ArticleRequest request) {
        validateArticle(request);
        long creatorId = getCurrentUserIdFromDb();
        long id = articleRepository.insertArticle(request, creatorId);
        return articleRepository.getArticleById(id);
    }

    public ArticleResponse editArticle(ArticleRequest request) {
        if (request.getId() == null || request.getId() <= 0)
            throw new IllegalArgumentException("Article id is required.");
        validateArticle(request);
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

    private void validateArticle(ArticleRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required.");
        if (r.getTicketId() == null || r.getTicketId() <= 0)
            throw new IllegalArgumentException("ticketId is required.");
        if (r.getDescription() == null || r.getDescription().isBlank())
            throw new IllegalArgumentException("description is required.");
        if (r.getArticleTypeId() == null || r.getArticleTypeId() <= 0)
            throw new IllegalArgumentException("articleTypeId is required.");
    }

    private long getCurrentUserIdFromDb() {
        String email = getAuthEmail();
        String username = getAuthUsername();
        return userRepository.findUserIdByEmail(email)
                .or(() -> userRepository.findUserIdByUsername(username))
                .orElseThrow(() -> new IllegalArgumentException("User not found in database."));
    }
}
