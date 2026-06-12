package hr.fer.helpster.controller;

import hr.fer.helpster.api.UserApi;
import hr.fer.helpster.models.*;
import hr.fer.helpster.service.UserService;
import hr.fer.helpster.validator.UserValidator;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController implements UserApi {

    private final UserService userService;

    @Override
    public ResponseEntity<UserResponse> createUser(UserRequest request) {
        UserValidator.validateCreate(request);
        UserResponse created = userService.createUser(request);
        return ResponseEntity.ok(created);
    }

    @Override
    public ResponseEntity<CheckUserUniqueResponse> checkUnique(String email, String username) {
        return ResponseEntity.ok(userService.checkUnique(email, username));
    }

    @Override
    public ResponseEntity<Void> deleteUser(Long id) {
        userService.deleteUser(id);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @Override
    public ResponseEntity<List<UserResponse>> getUsersByProjectId(Long projectId) {
        return ResponseEntity.ok(userService.getUsersByProjectId(projectId));
    }

    @Override
    public ResponseEntity<List<UserResponse>> getAgentsForProject(Long projectId) {
        return ResponseEntity.ok(userService.getAgentsForProject(projectId));
    }

    @Override
    public ResponseEntity<List<UserResponse>> getTicketCreatorsForProject(Long projectId) {
        return ResponseEntity.ok(userService.getTicketCreatorsForProject(projectId));
    }

    @Override
    public ResponseEntity<CurrentUserResponse> getUserFunctionsForCurrentUser() {
        return ResponseEntity.ok(userService.getUserFunctionsForCurrentUser());
    }

    @Override
    public ResponseEntity<List<UserFunctionOnProjectResponse>> getUserFunctionsForUser(Long userId) {
        return ResponseEntity.ok(userService.getUserFunctionsForUser(userId));
    }

    @Override
    public ResponseEntity<List<UserFunctionOnProjectResponse>> setUserFunctionsForUser(Long userId, List<@Valid UserFunctionOnProjectRequest> userFunctionOnProjectRequest) {
        return ResponseEntity.ok(userService.setUserFunctionsForUser(userId, userFunctionOnProjectRequest));
    }

    @Override
    public ResponseEntity<UserResponse> assignUserToProjects(AssignUserToProjectsRequest assignUserToProjectsRequest) {
        UserValidator.validateAssignUserToProjects(assignUserToProjectsRequest);
        return ResponseEntity.ok(userService.assignUserToProjects(assignUserToProjectsRequest));
    }
}
