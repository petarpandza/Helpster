package hr.fer.helpster.controller;

import hr.fer.helpster.api.ArticleApi;
import hr.fer.helpster.models.ArticleRequest;
import hr.fer.helpster.models.ArticleResponse;
import hr.fer.helpster.service.ArticleService;
import hr.fer.helpster.validator.ArticleValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ArticleController implements ArticleApi {

    private final ArticleService articleService;

    @Override
    public ResponseEntity<List<ArticleResponse>> getArticlesForTicket(Long ticketId) {
        ArticleValidator.validateGetArticlesForTicket(ticketId);
        return ResponseEntity.ok(articleService.getArticlesForTicket(ticketId));
    }

    @Override
    public ResponseEntity<ArticleResponse> createArticle(ArticleRequest request) {
        ArticleValidator.validateCreate(request);
        return ResponseEntity.ok(articleService.createArticle(request));
    }

    @Override
    public ResponseEntity<ArticleResponse> editArticle(ArticleRequest request) {
        ArticleValidator.validateEdit(request);
        return ResponseEntity.ok(articleService.editArticle(request));
    }

    @Override
    public ResponseEntity<Void> deleteArticle(Long id) {
        ArticleValidator.validateDelete(id);
        articleService.deleteArticle(id);
        return ResponseEntity.ok().build();
    }
}
