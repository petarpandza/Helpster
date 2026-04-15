package hr.fer.helpster.controller;

import hr.fer.helpster.api.CodebookApi;
import hr.fer.helpster.models.ArticleTypeResponse;
import hr.fer.helpster.models.TicketStatusResponse;
import hr.fer.helpster.models.UserFunctionResponse;
import hr.fer.helpster.service.CodebookService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CodebookController implements CodebookApi {

    private final CodebookService codebookService;

    @Override
    public ResponseEntity<List<TicketStatusResponse>> getTicketStatuses() {
        return ResponseEntity.ok(codebookService.getTicketStatuses());
    }

    @Override
    public ResponseEntity<List<ArticleTypeResponse>> getArticleTypes() {
        return ResponseEntity.ok(codebookService.getArticleTypes());
    }

    @Override
    public ResponseEntity<List<UserFunctionResponse>> getUserFunctions() {
        return ResponseEntity.ok(codebookService.getUserFunctions());
    }
}
