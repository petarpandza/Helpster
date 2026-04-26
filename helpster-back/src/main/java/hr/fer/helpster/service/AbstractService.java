package hr.fer.helpster.service;

import hr.fer.helpster.models.AuthUser;
import hr.fer.helpster.repository.UserRepository;
import hr.fer.helpster.security.jwt.CustomJwt;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Objects;

public abstract class AbstractService {

    @Autowired
    private UserRepository userRepository;

    protected String getBearerToken() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }
        if (authentication instanceof CustomJwt jwtAuth) {
            return jwtAuth.getToken().getTokenValue();
        }
        throw new IllegalStateException("Unsupported authentication type: " + authentication.getClass().getName());
    }

    protected AuthUser getAuthUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }

        String keycloakId;
        String name;

        if (authentication instanceof CustomJwt jwtAuth) {
            keycloakId = jwtAuth.getToken().getSubject();

            String first = jwtAuth.getFirstname();
            String last = jwtAuth.getLastname();
            name = (first != null && last != null)
                    ? (first + " " + last)
                    : Objects.toString(jwtAuth.getName(), "");
        } else {
            keycloakId = authentication.getName();
            name = authentication.getName();
        }

        String email = getAuthEmail();
        String username = getAuthUsername();

        Long userId = userRepository.findUserIdByEmail(email)
                .or(() -> userRepository.findUserIdByUsername(username))
                .orElseThrow(() -> new AccessDeniedException("User not found"));

        return new AuthUser(userId, keycloakId, name);
    }

    protected String getAuthEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }
        if (authentication instanceof CustomJwt jwtAuth) {
            return jwtAuth.getToken().getClaimAsString("email");
        }
        return null;
    }

    protected String getAuthUsername() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new IllegalStateException("No authenticated user in SecurityContext");
        }
        if (authentication instanceof CustomJwt jwtAuth) {
            return jwtAuth.getToken().getClaimAsString("preferred_username");
        }
        return null;
    }
}
