package hr.fer.helpster.controller;

import hr.fer.helpster.api.AnswerTemplateApi;
import hr.fer.helpster.models.AnswerTemplateRequest;
import hr.fer.helpster.models.AnswerTemplateResponse;
import hr.fer.helpster.service.AnswerTemplateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AnswerTemplateController implements AnswerTemplateApi {

    private static final String PROJECT_MANAGEMENT_AUTHORITY = "hasAuthority('role_project_admin')";

    private final AnswerTemplateService answerTemplateService;

    @Override
    public ResponseEntity<List<AnswerTemplateResponse>> getTemplatesForProject(Long projectId) {
        return ResponseEntity.ok(answerTemplateService.getTemplatesForProject(projectId));
    }

    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    @Override
    public ResponseEntity<List<AnswerTemplateResponse>> getTemplatesForProjectAdmin(Long projectId) {
        return ResponseEntity.ok(answerTemplateService.getTemplatesForProjectAdmin(projectId));
    }

    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    @Override
    public ResponseEntity<AnswerTemplateResponse> toggleAnswerTemplateStatus(Long id) {
        return ResponseEntity.ok(answerTemplateService.toggleAnswerTemplateStatus(id));
    }

    @Override
    public ResponseEntity<AnswerTemplateResponse> createAnswerTemplate(@RequestBody AnswerTemplateRequest request) {
        return ResponseEntity.ok(answerTemplateService.createAnswerTemplate(request));
    }

    @Override
    public ResponseEntity<AnswerTemplateResponse> updateAnswerTemplate(@RequestBody AnswerTemplateRequest request) {
        return ResponseEntity.ok(answerTemplateService.updateAnswerTemplate(request));
    }

    @Override
    public ResponseEntity<Void> deleteAnswerTemplate(Long id) {
        answerTemplateService.deleteAnswerTemplate(id);
        return ResponseEntity.ok().build();
    }
}
