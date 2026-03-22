package hr.fer.helpster.controller;

import hr.fer.helpster.api.UserApi;
import hr.fer.helpster.models.CheckUserUniqueResponse;
import hr.fer.helpster.models.CreateUserRequest;
import hr.fer.helpster.models.CreateUserResponse;
import hr.fer.helpster.models.UserResponse;
import hr.fer.helpster.service.UserAlreadyExistsException;
import hr.fer.helpster.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class UserController implements UserApi {

    private final UserService userService;
    private static final String USER_MANAGEMENT_AUTHORITY = "hasAuthority('role_manage-users')";

    @Override
    public ResponseEntity<CreateUserResponse> createUser(CreateUserRequest createUserRequest) {
        CreateUserResponse created = userService.createUser(createUserRequest);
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

}
