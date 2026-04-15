package hr.fer.helpster.controller;

import hr.fer.helpster.api.AnswerTemplateApi;
import hr.fer.helpster.models.AnswerTemplateResponse;
import hr.fer.helpster.service.AnswerTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnswerTemplateController implements AnswerTemplateApi {

    private final AnswerTemplateService answerTemplateService;

    @Override
    public ResponseEntity<List<AnswerTemplateResponse>> getTemplatesForProject(Long projectId) {
        return ResponseEntity.ok(answerTemplateService.getTemplatesForProject(projectId));
    }
}
