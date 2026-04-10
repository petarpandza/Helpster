package hr.fer.helpster.service;

import hr.fer.helpster.models.CreateUserRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Service
public class KeycloakAdminService {

    private final RestTemplate restTemplate = new RestTemplate();

    @Value("${KEYCLOAK_BASE_URL:http://localhost:8180}")
    private String keycloakBaseUrl;

    @Value("${KEYCLOAK_REALM:fer}")
    private String realm;

    /**
     * Uses the CALLER's bearer token (no backend admin credentials).
     * The caller must have sufficient permissions in the target realm (fer) to
     * query users.
     */
    public boolean usernameExists(String username, String bearerToken) {
        if (username == null || username.isBlank())
            return false;
        List<?> users = searchUsers(Map.of("username", username, "exact", "true"), bearerToken);
        return !users.isEmpty();
    }

    public boolean emailExists(String email, String bearerToken) {
        if (email == null || email.isBlank())
            return false;
        List<?> users = searchUsers(Map.of("email", email, "exact", "true"), bearerToken);
        return !users.isEmpty();
    }

    public String createUser(CreateUserRequest req, String bearerToken) {
        URI uri = URI.create(keycloakBaseUrl + "/admin/realms/" + realm + "/users");

        Map<String, Object> body = Map.of(
                "username", req.getUsername(),
                "email", req.getEmail(),
                "emailVerified", false,
                "firstName", req.getFirstName(),
                "lastName", req.getLastName(),
                "enabled", true,
                // create with a temporary password so the account can log in
                "credentials", List.of(Map.of(
                        "type", "password",
                        "temporary", true,
                        "value", "123")),
                "requiredActions", List.of("UPDATE_PASSWORD"));

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(bearerToken);
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            ResponseEntity<Void> resp = restTemplate.exchange(uri, HttpMethod.POST, new HttpEntity<>(body, headers),
                    Void.class);
            if (resp.getStatusCode() != HttpStatus.CREATED) {
                throw new IllegalStateException("Unexpected Keycloak response: " + resp.getStatusCode());
            }
            String location = Objects.toString(resp.getHeaders().getFirst(HttpHeaders.LOCATION), "");
            // location ends with /{id}
            int idx = location.lastIndexOf('/');
            return idx >= 0 ? location.substring(idx + 1) : location;
        } catch (HttpStatusCodeException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                // likely duplicate username/email on Keycloak side
                throw new UserAlreadyExistsException(true, true);
            }
            throw e;
        }
    }

    public void deleteUserById(String keycloakUserId, String bearerToken) {
        if (keycloakUserId == null || keycloakUserId.isBlank())
            return;
        URI uri = URI.create(keycloakBaseUrl + "/admin/realms/" + realm + "/users/" + keycloakUserId);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(bearerToken);

        restTemplate.exchange(uri, HttpMethod.DELETE, new HttpEntity<>(headers), Void.class);
    }

    public String findUserIdByUsernameOrEmail(String username, String email, String bearerToken) {
        if (username != null && !username.isBlank()) {
            String id = findFirstUserId(Map.of("username", username, "exact", "true"), bearerToken);
            if (id != null)
                return id;
        }
        if (email != null && !email.isBlank()) {
            return findFirstUserId(Map.of("email", email, "exact", "true"), bearerToken);
        }
        return null;
    }

    public void deleteUserByUsernameOrEmail(String username, String email, String bearerToken) {
        String id = findUserIdByUsernameOrEmail(username, email, bearerToken);
        if (id == null)
            return;
        deleteUserById(id, bearerToken);
    }

    @SuppressWarnings("rawtypes")
    private List<?> searchUsers(Map<String, String> queryParams, String bearerToken) {
        UriComponentsBuilder b = UriComponentsBuilder
                .fromUri(URI.create(keycloakBaseUrl + "/admin/realms/" + realm + "/users"))
                .queryParam("max", "1");
        for (Map.Entry<String, String> e : queryParams.entrySet()) {
            b.queryParam(e.getKey(), e.getValue());
        }
        URI uri = b.build(true).toUri();

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(bearerToken);

        ResponseEntity<List> resp = restTemplate.exchange(uri, HttpMethod.GET, new HttpEntity<>(headers), List.class);
        return resp.getBody() == null ? List.of() : resp.getBody();
    }

    private String findFirstUserId(Map<String, String> queryParams, String bearerToken) {
        List<?> users = searchUsers(queryParams, bearerToken);
        if (users.isEmpty())
            return null;
        Object first = users.get(0);
        if (first instanceof LinkedHashMap<?, ?> map) {
            Object id = map.get("id");
            return id == null ? null : id.toString();
        }
        return null;
    }
}
