package hr.fer.helpster.service;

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
}
