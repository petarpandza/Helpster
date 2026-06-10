package hr.fer.helpster.service;

import hr.fer.helpster.constant.HelpsterConstants;
import hr.fer.helpster.models.*;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.UserRepository;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ProjectService extends AbstractService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectService(ProjectRepository projectRepository, UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    public List<ProjectResponse> getAllProjects() {
        List<ProjectResponse> projects = projectRepository.getAllProjects();
        return attachFields(projects);
    }

    public List<ProjectResponse> getAllocatedProjectsForCurrentUser() {
        Long userId = getAuthUser().getId();
        List<ProjectResponse> projects = projectRepository.getProjectsForUser(userId);
        return attachFields(projects);
    }

    public List<FieldValueResponse> getFieldValuesForCurrentUser(Long projectId) {
        if (projectId != null && projectId <= 0) {
            throw new IllegalArgumentException("Invalid project id.");
        }

        if (projectId == null) {
            throw new IllegalArgumentException("projectId is required.");
        }
        ensureCurrentUserAllocatedToProject(projectId);
        return projectRepository.getFieldValues(projectId);
    }

    public FieldValueResponse createFieldValue(FieldValueRequest request) {
        validateCreateFieldValue(request);
        long id = projectRepository.insertFieldValue(request.getFieldId(), request.getName().trim());
        return projectRepository.getFieldValueById(id);
    }

    public void deleteFieldValue(long fieldValueId) {
        if (fieldValueId <= 0)
            throw new IllegalArgumentException("Invalid field value id.");
        if (projectRepository.fieldValueInUse(fieldValueId)) {
            throw new IllegalArgumentException("Cannot delete field value because it is used by tickets.");
        }
        int deleted = projectRepository.deleteFieldValue(fieldValueId);
        if (deleted == 0)
            throw new IllegalArgumentException("Field value not found.");
    }

    public FieldValueResponse updateFieldValue(long fieldValueId, FieldValueRequest request) {
        if (fieldValueId <= 0)
            throw new IllegalArgumentException("Invalid field value id.");
        validateUpdateFieldValue(request);
        int updated = projectRepository.updateFieldValueName(fieldValueId, request.getName().trim());
        if (updated == 0)
            throw new IllegalArgumentException("Field value not found.");
        return projectRepository.getFieldValueById(fieldValueId);
    }

    public void deleteProject(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        int deleted = projectRepository.deleteProject(projectId);
        if (deleted == 0)
            throw new IllegalArgumentException("Project not found.");
    }

    @Transactional
    public ProjectResponse createProject(ProjectRequest request) {
        validateCreateProject(request);
        boolean autoAssignEnabled = isAutoAssignEnabled(request);

        long projectId = projectRepository.insertProject(
                request.getShortName().trim(),
                request.getLongName().trim(),
                autoAssignEnabled,
                autoAssignEnabled ? request.getAutoAssignDelayMinutes() : null);

        for (String f : request.getFields()) {
            projectRepository.insertProjectField(projectId, f.trim());
        }

        Long creatorUserId = getAuthUser().getId();
        userRepository.assignUserToProjects(creatorUserId, List.of(projectId));

        List<SqlParameterSource> creatorFunctionParams = List.of(
                new MapSqlParameterSource()
                        .addValue("user_id", creatorUserId)
                        .addValue("project_id", projectId)
                        .addValue("user_function_id", HelpsterConstants.FUNCTION_PROJECT_ADMIN)
                        .addValue("active", 1),
                new MapSqlParameterSource()
                        .addValue("user_id", creatorUserId)
                        .addValue("project_id", projectId)
                        .addValue("user_function_id", HelpsterConstants.FUNCTION_USER_ADMIN)
                        .addValue("active", 1)
        );
        userRepository.upsertUserFunctionsOnProject(creatorUserId, creatorFunctionParams);

        ProjectResponse project = projectRepository.getProjectById(projectId);
        return attachFields(List.of(project)).getFirst();
    }

    public List<ProjectFieldResponse> getProjectFields(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        return projectRepository.getProjectFields(projectId);
    }

    @Transactional
    public ProjectResponse updateProject(long projectId, ProjectRequest request) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        validateCreateProject(request);
        boolean autoAssignEnabled = isAutoAssignEnabled(request);

        int updated = projectRepository.updateProject(
                projectId,
                request.getShortName().trim(),
                request.getLongName().trim(),
                autoAssignEnabled,
                autoAssignEnabled ? request.getAutoAssignDelayMinutes() : null);
        if (updated == 0)
            throw new IllegalArgumentException("Project not found.");

        List<ProjectFieldResponse> existing = projectRepository.getProjectFields(projectId);

        int common = Math.min(existing.size(), request.getFields().size());
        for (int i = 0; i < common; i++) {
            long fieldId = existing.get(i).getId();
            String newName = request.getFields().get(i).trim();
            projectRepository.updateFieldName(fieldId, newName);
        }

        for (int i = existing.size(); i < request.getFields().size(); i++) {
            projectRepository.insertProjectField(projectId, request.getFields().get(i).trim());
        }

        for (int i = request.getFields().size(); i < existing.size(); i++) {
            ProjectFieldResponse f = existing.get(i);
            if (f.getHasValues()) {
                throw new IllegalArgumentException("Cannot delete field '" + f.getName() + "' because it has values.");
            }
            projectRepository.deleteField(f.getId());
        }

        ProjectResponse project = projectRepository.getProjectById(projectId);
        return attachFields(List.of(project)).getFirst();
    }

    private void validateCreateProject(ProjectRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");

        if (isBlank(r.getShortName()) || r.getShortName().trim().length() > 15) {
            throw new IllegalArgumentException("shortName is required (max 15)");
        }
        if (isBlank(r.getLongName()) || r.getLongName().trim().length() > 100) {
            throw new IllegalArgumentException("longName is required (max 100)");
        }
        if (r.getFields() == null || r.getFields().isEmpty() || r.getFields().size() > 6) {
            throw new IllegalArgumentException("fields must contain between 1 and 6 items");
        }
        if (isAutoAssignEnabled(r)
                && (r.getAutoAssignDelayMinutes() == null || r.getAutoAssignDelayMinutes() <= 0)) {
            throw new IllegalArgumentException("autoAssignDelayMinutes is required when auto assign is enabled");
        }
        for (String f : r.getFields()) {
            if (isBlank(f) || f.trim().length() > 100) {
                throw new IllegalArgumentException("field name is required (max 100)");
            }
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private boolean isAutoAssignEnabled(ProjectRequest r) {
        return Boolean.TRUE.equals(r.getAutoAssignEnabled());
    }

    private void validateCreateFieldValue(FieldValueRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");
        if (r.getFieldId() <= 0)
            throw new IllegalArgumentException("fieldId is required");
        if (isBlank(r.getName()) || r.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    private void validateUpdateFieldValue(FieldValueRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");
        if (isBlank(r.getName()) || r.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    private void ensureCurrentUserAllocatedToProject(long projectId) {
        Long userId = getAuthUser().getId();
        if (!projectRepository.isUserAllocatedToProject(userId, projectId)) {
            throw new IllegalArgumentException("User is not allocated to this project.");
        }
    }

    private List<ProjectResponse> attachFields(List<ProjectResponse> projects) {
        if (projects == null || projects.isEmpty())
            return List.of();

        List<Long> ids = projects.stream().map(ProjectResponse::getId).toList();
        var byProject = projectRepository.getFieldsForProjects(ids);

        return projects.stream()
                .map(p -> new ProjectResponse()
                        .id(p.getId())
                        .shortName(p.getShortName())
                        .longName(p.getLongName())
                        .fields(byProject.getOrDefault(p.getId(), List.of()))
                        .autoAssignEnabled(p.getAutoAssignEnabled())
                        .autoAssignDelayMinutes(p.getAutoAssignDelayMinutes())
                        .createdAt(p.getCreatedAt())
                        .modifiedAt(p.getModifiedAt()))
                .toList();
    }
}
