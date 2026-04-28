package hr.fer.helpster.service;

import hr.fer.helpster.models.*;
import hr.fer.helpster.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.SqlParameterSource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService extends AbstractService {
    private final UserRepository userRepository;
    private final KeycloakAdminService keycloakAdminService;

    public CheckUserUniqueResponse checkUnique(String email, String username) {
        String bearer = getBearerToken();
        boolean emailTaken = false;
        boolean usernameTaken = false;

        if (email != null && !email.isBlank()) {
            emailTaken = userRepository.emailExists(email) || keycloakAdminService.emailExists(email, bearer);
        }
        if (username != null && !username.isBlank()) {
            usernameTaken = userRepository.usernameExists(username)
                    || keycloakAdminService.usernameExists(username, bearer);
        }

        return new CheckUserUniqueResponse().emailTaken(emailTaken).usernameTaken(usernameTaken);
    }

    public UserResponse createUser(UserRequest request) {
        validate(request);
        String bearer = getBearerToken();

        var unique = checkUnique(request.getEmail(), request.getUsername());
        if (unique.getEmailTaken() || unique.getUsernameTaken()) {
            throw new UserAlreadyExistsException(unique.getEmailTaken(), unique.getUsernameTaken());
        }

        String keycloakId = null;
        try {
            keycloakId = keycloakAdminService.createUser(request, bearer);
            long dbId = userRepository.insertUser(request);
            return userRepository.getUserById(dbId).keycloakId(keycloakId);
        } catch (RuntimeException e) {
            if (keycloakId != null) {
                try {
                    keycloakAdminService.deleteUserById(keycloakId, bearer);
                } catch (Exception ignored) {
                }
            }
            if (e instanceof DataIntegrityViolationException) {
                throw new UserAlreadyExistsException(true, true);
            }
            throw e;
        }
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.getAllUsers();
    }

    public List<UserResponse> getUsersByProjectId(long projectId) {
        return userRepository.getUsersByProjectId(projectId);
    }

    public List<UserResponse> getAgentsForProject(long projectId) {
        return userRepository.getAgentsForProject(projectId);
    }

    @Transactional
    public void deleteUser(long userId) {
        UserResponse foundUser;
        try {
            foundUser = userRepository.getUserById(userId);
        } catch (EmptyResultDataAccessException e) {
            throw new IllegalArgumentException("User not found");
        }

        String bearer = getBearerToken();
        keycloakAdminService.deleteUserByUsernameOrEmail(foundUser.getUsername(), foundUser.getEmail(), bearer);

        int deleted = userRepository.deleteUser(userId);
        if (deleted != 1) {
            throw new IllegalArgumentException("User not found");
        }
    }

    public List<UserFunctionOnProjectResponse> getUserFunctionsForUser(long userId) {
        return userRepository.getUserFunctionsForUser(userId);
    }

    public List<UserFunctionOnProjectResponse> getFunctionsForProject(long userId, long projectId) {
        return getUserFunctionsForUser(userId).stream()
                .filter(f -> f.getProjectId() == projectId)
                .filter(f -> Boolean.TRUE.equals(f.getSelected()))
                .toList();
    }

    public boolean hasFunctionOnProject(long userId, long functionId, long projectId) {
        return getFunctionsForProject(userId, projectId).stream()
                .anyMatch(f -> f.getUserFunctionId() == functionId);
    }

    public boolean hasFunctionNameOnProject(long userId, long projectId, String functionName) {
        if (functionName == null || functionName.isBlank()) {
            return false;
        }

        String normalizedFunctionName = functionName.trim().toLowerCase(Locale.ROOT);
        return getFunctionsForProject(userId, projectId).stream()
                .map(UserFunctionOnProjectResponse::getUserFunctionName)
                .filter(name -> name != null && !name.isBlank())
                .map(name -> name.trim().toLowerCase(Locale.ROOT))
                .anyMatch(normalizedFunctionName::equals);
    }

    public CurrentUserResponse getUserFunctionsForCurrentUser() {
        AuthUser authUser = getAuthUser();
        UserResponse user = userRepository.getUserById(authUser.getId());
        List<UserFunctionOnProjectResponse> functions = userRepository.getUserFunctionsForUser(authUser.getId());

        return new CurrentUserResponse()
                .userId(authUser.getId())
                .username(user.getUsername())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .functions(functions);
    }

    @Transactional
    public List<UserFunctionOnProjectResponse> setUserFunctionsForUser(long userId, List<UserFunctionOnProjectRequest> requests) {
        if (requests == null || requests.isEmpty()) {
            return getUserFunctionsForUser(userId);
        }

        List<SqlParameterSource> batchParams = requests.stream()
                .map(req -> new MapSqlParameterSource()
                        .addValue("user_id", userId)
                        .addValue("project_id", req.getProjectId())
                        .addValue("user_function_id", req.getUserFunctionId())
                        .addValue("active", Boolean.TRUE.equals(req.getSelected()) ? 1 : 0))
                .map(p -> (SqlParameterSource) p)
                .toList();

        userRepository.upsertUserFunctionsOnProject(userId, batchParams);
        return getUserFunctionsForUser(userId);
    }

    private void validate(UserRequest r) {
        if (r == null)
            throw new IllegalArgumentException("Request is required");

        if (isBlank(r.getFirstName()) || r.getFirstName().length() > 30) {
            throw new IllegalArgumentException("firstName is required (max 30)");
        }
        if (isBlank(r.getLastName()) || r.getLastName().length() > 30) {
            throw new IllegalArgumentException("lastName is required (max 30)");
        }
        if (isBlank(r.getEmail()) || r.getEmail().length() > 255) {
            throw new IllegalArgumentException("email is required (max 255)");
        }
        if (isBlank(r.getUsername()) || r.getUsername().length() > 255) {
            throw new IllegalArgumentException("username is required (max 255)");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
