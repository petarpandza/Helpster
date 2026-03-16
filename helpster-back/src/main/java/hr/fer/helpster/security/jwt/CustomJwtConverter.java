package hr.fer.helpster.security.jwt;

import org.springframework.core.convert.converter.Converter;
import org.springframework.lang.NonNull;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public class CustomJwtConverter implements Converter<Jwt, CustomJwt> {

    @Override
    public CustomJwt convert(@NonNull Jwt jwt) {
        // Extract claims and authorities as needed
        Collection<GrantedAuthority> authorities = extractAuthorities(jwt);

        // You can also map other information from the Jwt to the custom token
        var customJwt = new CustomJwt(jwt, authorities);
        customJwt.setFirstname(jwt.getClaimAsString("given_name"));
        customJwt.setLastname(jwt.getClaimAsString("family_name"));
        return customJwt;
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        var authorities = new ArrayList<GrantedAuthority>();

        // Realm roles (realm_access.roles)
        var realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess != null) {
            addRolesFromContainer(authorities, realmAccess);
        }

        // Client roles (resource_access.<client>.roles)
        var resourceAccess = jwt.getClaimAsMap("resource_access");
        if (resourceAccess != null) {
            for (Object v : resourceAccess.values()) {
                if (v instanceof Map<?, ?> clientAccess) {
                    // noinspection unchecked
                    addRolesFromContainer(authorities, (Map<String, Object>) clientAccess);
                }
            }
        }

        return authorities;
    }

    private void addRolesFromContainer(
            Collection<GrantedAuthority> authorities,
            Map<String, Object> container) {
        Object roles = container.get("roles");
        if (!(roles instanceof List<?> list)) {
            return;
        }

        for (Object r : list) {
            if (r == null)
                continue;
            String role = String.valueOf(r);
            String authority = role.startsWith("role_") ? role : ("role_" + role);
            authorities.add(new SimpleGrantedAuthority(authority));
        }
    }
}