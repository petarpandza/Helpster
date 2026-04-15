package hr.fer.helpster.service;

import hr.fer.helpster.models.ArticleTypeResponse;
import hr.fer.helpster.models.TicketStatusResponse;
import hr.fer.helpster.models.UserFunctionResponse;
import hr.fer.helpster.repository.CodebookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CodebookService {

    private final CodebookRepository codebookRepository;

    public List<TicketStatusResponse> getTicketStatuses() {
        return codebookRepository.getTicketStatuses();
    }

    public List<ArticleTypeResponse> getArticleTypes() {
        return codebookRepository.getArticleTypes();
    }

    public List<UserFunctionResponse> getUserFunctions() {
        return codebookRepository.getUserFunctions();
    }
}
