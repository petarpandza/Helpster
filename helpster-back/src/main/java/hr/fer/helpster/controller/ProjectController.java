package hr.fer.helpster.controller;

import hr.fer.helpster.models.CreateProjectRequest;
import hr.fer.helpster.models.CreateProjectResponse;
import hr.fer.helpster.models.CreateFieldValueRequest;
import hr.fer.helpster.models.CreateFieldValueResponse;
import hr.fer.helpster.models.FieldValueAdminResponse;
import hr.fer.helpster.models.UpdateFieldValueRequest;
import hr.fer.helpster.models.ProjectFieldResponse;
import hr.fer.helpster.models.ProjectResponse;
import hr.fer.helpster.service.ProjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/project")
@CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = { RequestMethod.GET, RequestMethod.POST,
        RequestMethod.OPTIONS })
public class ProjectController {

    private final ProjectService projectService;
    private static final String PROJECT_MANAGEMENT_AUTHORITY = "hasAuthority('role_project_admin')";

    public ProjectController(ProjectService projectService) {
        this.projectService = projectService;
    }

    @GetMapping("/getAllProjects")
    public List<ProjectResponse> getAllProjects() {
        return projectService.getAllProjects();
    }

    @GetMapping("/getAllocatedProjects")
    public ResponseEntity<?> getAllocatedProjects() {
        try {
            return ResponseEntity.ok(projectService.getAllocatedProjectsForCurrentUser());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @PostMapping("/deleteProject/{id}")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> deleteProject(@PathVariable("id") long id) {
        try {
            projectService.deleteProject(id);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @PostMapping("/createProject")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> createProject(@RequestBody CreateProjectRequest request) {
        try {
            CreateProjectResponse created = projectService.createProject(request);
            return ResponseEntity.ok(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @GetMapping("/getProjectFields/{id}")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public List<ProjectFieldResponse> getProjectFields(@PathVariable("id") long id) {
        return projectService.getProjectFields(id);
    }

    @PostMapping("/updateProject/{id}")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> updateProject(@PathVariable("id") long id, @RequestBody CreateProjectRequest request) {
        try {
            projectService.updateProject(id, request);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @GetMapping("/getFieldValues")
    public List<FieldValueAdminResponse> getFieldValues(@RequestParam(required = false) Long projectId) {
        return projectService.getFieldValuesForCurrentUser(projectId);
    }

    @PostMapping("/createFieldValue")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> createFieldValue(@RequestBody CreateFieldValueRequest request) {
        try {
            CreateFieldValueResponse created = projectService.createFieldValue(request);
            return ResponseEntity.ok(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @PostMapping("/deleteFieldValue/{id}")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> deleteFieldValue(@PathVariable("id") long id) {
        try {
            projectService.deleteFieldValue(id);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @PostMapping("/updateFieldValue/{id}")
    @PreAuthorize(PROJECT_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> updateFieldValue(@PathVariable("id") long id,
            @RequestBody UpdateFieldValueRequest request) {
        try {
            projectService.updateFieldValue(id, request);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }
}
