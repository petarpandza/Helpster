package hr.fer.helpster.service;

import hr.fer.helpster.models.CreateProjectRequest;
import hr.fer.helpster.models.CreateProjectResponse;
import hr.fer.helpster.models.CreateFieldValueRequest;
import hr.fer.helpster.models.CreateFieldValueResponse;
import hr.fer.helpster.models.FieldValueAdminResponse;
import hr.fer.helpster.models.UpdateFieldValueRequest;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.repository.ProjectRepository;
import hr.fer.helpster.repository.UserRepository;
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
        Long userId = getCurrentUserIdFromDb();
        List<ProjectResponse> projects = projectRepository.getProjectsForUser(userId);
        return attachFields(projects);
    }

    public List<FieldValueAdminResponse> getFieldValues(Long projectId) {
        if (projectId != null && projectId <= 0) {
            throw new IllegalArgumentException("Invalid project id.");
        }
        return projectRepository.getFieldValues(projectId);
    }

    public List<FieldValueAdminResponse> getFieldValuesForCurrentUser(Long projectId) {
        if (projectId != null && projectId <= 0) {
            throw new IllegalArgumentException("Invalid project id.");
        }

        boolean isAdmin = getAuthUser().getRoles().contains("project_admin");
        if (isAdmin) {
            return projectRepository.getFieldValues(projectId);
        }

        if (projectId == null) {
            throw new IllegalArgumentException("projectId is required.");
        }
        ensureCurrentUserAllocatedToProject(projectId);
        return projectRepository.getFieldValues(projectId);
    }

    public CreateFieldValueResponse createFieldValue(CreateFieldValueRequest request) {
        validateCreateFieldValue(request);
        long id = projectRepository.insertFieldValue(request.getFieldId(), request.getName().trim());
        return new CreateFieldValueResponse().id(id);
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

    public void updateFieldValue(long fieldValueId, UpdateFieldValueRequest request) {
        if (fieldValueId <= 0)
            throw new IllegalArgumentException("Invalid field value id.");
        validateUpdateFieldValue(request);
        int updated = projectRepository.updateFieldValueName(fieldValueId, request.getName().trim());
        if (updated == 0)
            throw new IllegalArgumentException("Field value not found.");
    }

    public void deleteProject(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        int deleted = projectRepository.deleteProject(projectId);
        if (deleted == 0)
            throw new IllegalArgumentException("Project not found.");
    }

    @Transactional
    public CreateProjectResponse createProject(CreateProjectRequest request) {
        validateCreateProject(request);

        long projectId = projectRepository.insertProject(
                request.getShortName().trim(),
                request.getLongName().trim());

        for (String f : request.getFields()) {
            projectRepository.insertProjectField(projectId, f.trim());
        }

        return new CreateProjectResponse().id(projectId);
    }

    public List<ProjectFieldResponse> getProjectFields(long projectId) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        return projectRepository.getProjectFields(projectId);
    }

    @Transactional
    public void updateProject(long projectId, CreateProjectRequest request) {
        if (projectId <= 0)
            throw new IllegalArgumentException("Invalid project id.");
        validateCreateProject(request);

        int updated = projectRepository.updateProject(
                projectId,
                request.getShortName().trim(),
                request.getLongName().trim());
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
    }

    private void validateCreateProject(CreateProjectRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");

        if (isBlank(r.getShortName()) || r.getShortName().trim().length() > 15) {
            throw new IllegalArgumentException("shortName is required (max 15)");
        }
        if (isBlank(r.getLongName()) || r.getLongName().trim().length() > 100) {
            throw new IllegalArgumentException("longName is required (max 100)");
        }
        if (r.getFields() == null || r.getFields().size() < 1 || r.getFields().size() > 6) {
            throw new IllegalArgumentException("fields must contain between 1 and 6 items");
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

    private void validateCreateFieldValue(CreateFieldValueRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");
        if (r.getFieldId() <= 0)
            throw new IllegalArgumentException("fieldId is required");
        if (isBlank(r.getName()) || r.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    private void validateUpdateFieldValue(UpdateFieldValueRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");
        if (isBlank(r.getName()) || r.getName().trim().length() > 100) {
            throw new IllegalArgumentException("name is required (max 100)");
        }
    }

    private Long getCurrentUserIdFromDb() {
        String email = getAuthEmail();
        String username = getAuthUsername();

        return userRepository.findUserIdByEmail(email)
                .or(() -> userRepository.findUserIdByUsername(username))
                .orElseThrow(() -> new IllegalArgumentException("User not found in database."));
    }

    private void ensureCurrentUserAllocatedToProject(long projectId) {
        Long userId = getCurrentUserIdFromDb();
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
                        .fields(byProject.getOrDefault(p.getId(), List.of())))
                .toList();
    }
}
