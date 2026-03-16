package hr.fer.helpster.service;

import hr.fer.helpster.models.AuthUser;
import hr.fer.helpster.security.jwt.CustomJwt;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Objects;

public abstract class AbstractService {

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

        if (authentication instanceof CustomJwt jwtAuth) {
            String id = jwtAuth.getToken().getSubject();

            String first = jwtAuth.getFirstname();
            String last = jwtAuth.getLastname();
            String name = (first != null && last != null)
                    ? (first + " " + last)
                    : Objects.toString(jwtAuth.getName(), "");

            List<String> roles = jwtAuth.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .filter(Objects::nonNull)
                    .map(r -> r.startsWith("role_") ? r.substring("role_".length()) : r)
                    .toList();

            return new AuthUser(id, name, roles);
        }

        String id = authentication.getName();
        String name = authentication.getName();
        List<String> roles = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(Objects::nonNull)
                .filter(r -> r.startsWith("role_"))
                .map(r -> r.substring(5)) // "role_".length()
                .toList();

        return new AuthUser(id, name, roles);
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
