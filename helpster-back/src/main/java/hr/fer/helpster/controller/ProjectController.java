package hr.fer.helpster.controller;

import hr.fer.helpster.api.ProjectApi;
import hr.fer.helpster.models.*;
import hr.fer.helpster.service.ProjectService;
import hr.fer.helpster.validator.ProjectValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProjectController implements ProjectApi {

    private final ProjectService projectService;
    private static final String PROJECT_MANAGEMENT_AUTHORITY = "hasAuthority('role_project_admin')";

    @Override
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @Override
    public ResponseEntity<List<ProjectResponse>> getAllocatedProjects() {
        return ResponseEntity.ok(projectService.getAllocatedProjectsForCurrentUser());
    }

    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    @Override
    public ResponseEntity<ProjectResponse> createProject(@RequestBody ProjectRequest request) {
        ProjectValidator.validateCreate(request);
        return ResponseEntity.ok(projectService.createProject(request));
    }

    @Override
    public ResponseEntity<List<FieldValueResponse>> getFieldValues(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(projectService.getFieldValuesForCurrentUser(projectId));
    }

    @Override
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<FieldValueResponse> createFieldValue(@RequestBody FieldValueRequest request) {
        ProjectValidator.validateCreateFieldValue(request);
        return ResponseEntity.ok(projectService.createFieldValue(request));
    }

    @Override
    public ResponseEntity<Void> deleteFieldValue(Long id) {
        projectService.deleteFieldValue(id);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> deleteProject(Long id) {
        projectService.deleteProject(id);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<List<ProjectFieldResponse>> getProjectFields(Long id) {
        return ResponseEntity.ok(projectService.getProjectFields(id));
    }

    @Override
    public ResponseEntity<FieldValueResponse> updateFieldValue(Long id, FieldValueRequest request) {
        ProjectValidator.validateUpdateFieldValue(request);
        return ResponseEntity.ok(projectService.updateFieldValue(id, request));
    }

    @Override
    public ResponseEntity<ProjectResponse> updateProject(Long id, ProjectRequest request) {
        ProjectValidator.validateCreate(request);
        return ResponseEntity.ok(projectService.updateProject(id, request));
    }
}
