package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.AnswerTemplateRequest;
import hr.fer.helpster.models.AnswerTemplateResponse;
import hr.fer.helpster.repository.AnswerTemplateRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AnswerTemplateService {

    private final AnswerTemplateRepository answerTemplateRepository;

    public List<AnswerTemplateResponse> getTemplatesForProject(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        return answerTemplateRepository.getTemplatesForProject(projectId);
    }

    public List<AnswerTemplateResponse> getTemplatesForProjectAdmin(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        return answerTemplateRepository.getTemplatesForProjectAdmin(projectId);
    }

    public AnswerTemplateResponse createAnswerTemplate(AnswerTemplateRequest request) {
        validateCreate(request);
        int active = resolveActiveForCreate(request.getActive());
        long id = answerTemplateRepository.insert(request, active);
        return answerTemplateRepository.getById(id);
    }

    public AnswerTemplateResponse updateAnswerTemplate(AnswerTemplateRequest request) {
        if (request.getId() == null || request.getId() <= 0)
            throw new IllegalArgumentException("Answer template id is required.");
        validateWriteFields(request);
        if (request.getActive() != null && request.getActive() == HelpsterConstants.STATUS_DELETED)
            throw new IllegalArgumentException("Use deleteAnswerTemplate to remove a template.");
        var existing = answerTemplateRepository.findById(request.getId())
                .orElseThrow(() -> new IllegalArgumentException("Answer template not found."));
        if (existing.getActive() != null && existing.getActive() == HelpsterConstants.STATUS_DELETED)
            throw new IllegalArgumentException("Cannot update a deleted answer template.");
        int active = request.getActive() != null
                ? request.getActive()
                : (existing.getActive() != null ? existing.getActive() : HelpsterConstants.STATUS_ACTIVE);
        validateActiveForWrite(active);
        int updated = answerTemplateRepository.update(request.getId(), request, active);
        if (updated == 0)
            throw new IllegalArgumentException("Answer template not found.");
        return answerTemplateRepository.getById(request.getId());
    }

    public AnswerTemplateResponse toggleAnswerTemplateStatus(long id) {
        if (id <= 0)
            throw new IllegalArgumentException("Invalid answer template id.");
        int updated = answerTemplateRepository.toggleActiveStatus(id);
        if (updated == 0)
            throw new IllegalArgumentException(
                    "Answer template not found or not active/deactivated (toggle applies only to status 1 and 2).");
        return answerTemplateRepository.getById(id);
    }

    public void deleteAnswerTemplate(long id) {
        if (id <= 0)
            throw new IllegalArgumentException("Invalid answer template id.");
        int deleted = answerTemplateRepository.softDelete(id);
        if (deleted == 0)
            throw new IllegalArgumentException("Answer template not found.");
    }

    private void validateCreate(AnswerTemplateRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required.");
        if (r.getProjectId() == null || r.getProjectId() <= 0)
            throw new IllegalArgumentException("projectId is required.");
        validateWriteFields(r);
    }

    private void validateWriteFields(AnswerTemplateRequest r) {
        if (r.getName() == null || r.getName().isBlank())
            throw new IllegalArgumentException("name is required.");
        if (r.getName().length() > 100)
            throw new IllegalArgumentException("name must be at most 100 characters.");
        if (r.getContent() == null || r.getContent().isBlank())
            throw new IllegalArgumentException("content is required.");
        if (r.getContent().length() > 10000)
            throw new IllegalArgumentException("content must be at most 10000 characters.");
        if (r.getProjectId() == null || r.getProjectId() <= 0)
            throw new IllegalArgumentException("projectId is required.");
    }

    private int resolveActiveForCreate(Integer active) {
        if (active == null)
            return HelpsterConstants.STATUS_ACTIVE;
        if (active == HelpsterConstants.STATUS_DELETED)
            throw new IllegalArgumentException("Cannot create a deleted template.");
        validateActiveForWrite(active);
        return active;
    }

    private void validateActiveForWrite(int active) {
        if (active != HelpsterConstants.STATUS_ACTIVE
                && active != HelpsterConstants.STATUS_INACTIVE) {
            throw new IllegalArgumentException("active must be 1 (active) or 2 (deactivated).");
        }
    }
}
