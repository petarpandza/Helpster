package hr.fer.helpster.controller;

import hr.fer.helpster.api.UserApi;
import hr.fer.helpster.models.*;
import hr.fer.helpster.service.UserService;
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
    public ResponseEntity<List<UserFunctionOnProjectResponse>> getUserFunctionsOnProjects() {
        return ResponseEntity.ok(userService.getUserFunctionsOnProjects());
    }

    @Override
    public ResponseEntity<List<UserFunctionOnProjectResponse>> setUserFunctionsOnProjects(
            List<UserFunctionOnProjectRequest> requests) {
        return ResponseEntity.ok(userService.setUserFunctionsOnProjects(requests));
    }
}
