package hr.fer.helpster.controller;

import hr.fer.helpster.models.CheckUserUniqueResponse;
import hr.fer.helpster.models.CreateUserRequest;
import hr.fer.helpster.models.CreateUserResponse;
import hr.fer.helpster.models.UserResponse;
import hr.fer.helpster.service.UserAlreadyExistsException;
import hr.fer.helpster.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpStatusCodeException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "http://localhost:4200", allowedHeaders = "*", methods = { RequestMethod.GET, RequestMethod.POST,
        RequestMethod.DELETE, RequestMethod.OPTIONS })
public class UserController {

    private final UserService userService;
    private static final String USER_MANAGEMENT_AUTHORITY = "hasAuthority('role_manage-users')";

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/checkUnique")
    public CheckUserUniqueResponse checkUnique(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String username) {
        return userService.checkUnique(email, username);
    }

    @PostMapping("/createUser")
    @PreAuthorize(USER_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> createUser(@RequestBody CreateUserRequest request) {
        try {
            CreateUserResponse created = userService.createUser(request);
            return ResponseEntity.ok(created);
        } catch (UserAlreadyExistsException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
                    "error", "USER_ALREADY_EXISTS",
                    "emailTaken", e.isEmailTaken(),
                    "usernameTaken", e.isUsernameTaken()));
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.FORBIDDEN) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "error", "INSUFFICIENT_KEYCLOAK_PERMISSIONS",
                        "message", "Caller does not have permission to manage users in Keycloak realm."));
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "error", "KEYCLOAK_ERROR",
                    "message", "Keycloak request failed"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }

    @GetMapping("/getAllUsers")
    @PreAuthorize(USER_MANAGEMENT_AUTHORITY)
    public List<UserResponse> getAllUsers() {
        return userService.getAllUsers();
    }

    @PostMapping("/deleteUser/{id}")
    @PreAuthorize(USER_MANAGEMENT_AUTHORITY)
    public ResponseEntity<?> deleteUser(@PathVariable("id") long id) {
        try {
            userService.deleteUser(id);
            return ResponseEntity.ok(Map.of("ok", true));
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.FORBIDDEN) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                        "error", "INSUFFICIENT_KEYCLOAK_PERMISSIONS",
                        "message", "Caller does not have permission to manage users in Keycloak realm."));
            }
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(Map.of(
                    "error", "KEYCLOAK_ERROR",
                    "message", "Keycloak request failed"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of(
                    "error", "VALIDATION_ERROR",
                    "message", e.getMessage()));
        }
    }
}
