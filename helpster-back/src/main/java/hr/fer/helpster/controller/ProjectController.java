package hr.fer.helpster.controller;

import hr.fer.helpster.api.ProjectApi;
import hr.fer.helpster.models.CreateProjectRequest;
import hr.fer.helpster.models.CreateProjectResponse;
import hr.fer.helpster.models.CreateFieldValueRequest;
import hr.fer.helpster.models.CreateFieldValueResponse;
import hr.fer.helpster.models.FieldValueAdminResponse;
import hr.fer.helpster.models.UpdateFieldValueRequest;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.service.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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

    @GetMapping("/getAllProjects")
    public ResponseEntity<List<ProjectResponse>> getAllProjects() {
        return ResponseEntity.ok(projectService.getAllProjects());
    }

    @GetMapping("/getAllocatedProjects")
    public ResponseEntity<List<ProjectResponse>> getAllocatedProjects() {
        return ResponseEntity.ok(projectService.getAllocatedProjectsForCurrentUser());
    }

    @PostMapping("/createProject")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<CreateProjectResponse> createProject(@RequestBody CreateProjectRequest request) {
        CreateProjectResponse created = projectService.createProject(request);
        return ResponseEntity.ok(created);
    }

    @GetMapping("/getFieldValues")
    public ResponseEntity<List<FieldValueAdminResponse>> getFieldValues(@RequestParam(required = false) Long projectId) {
        return ResponseEntity.ok(projectService.getFieldValuesForCurrentUser(projectId));
    }

    @PostMapping("/createFieldValue")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<CreateFieldValueResponse> createFieldValue(@RequestBody CreateFieldValueRequest request) {
        CreateFieldValueResponse created = projectService.createFieldValue(request);
        return ResponseEntity.ok(created);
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
        projectService.getProjectFields(id);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> updateFieldValue(Long id, UpdateFieldValueRequest updateFieldValueRequest) {
        projectService.updateFieldValue(id, updateFieldValueRequest);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<Void> updateProject(Long id, CreateProjectRequest createProjectRequest) {
        projectService.updateProject(id, createProjectRequest);
        return ResponseEntity.ok().build();
    }
}
