package com.peerlearn.forum.security;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** Lit l'identite dans le JWT : claims accountId, role, realm_access.roles. */
@Component
public class CurrentUserResolver {

    public CurrentUser resolve() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Jwt jwt)) {
            return new CurrentUser(null, null);
        }
        return fromJwt(jwt);
    }

    public CurrentUser fromJwt(Jwt jwt) {
        Long id = jwt.getClaim("accountId") instanceof Number n ? n.longValue() : null;
        return new CurrentUser(id, role(jwt));
    }

    private String role(Jwt jwt) {
        if (jwt.getClaim("role") instanceof String r) {
            return r.toUpperCase();
        }
        Map<String, Object> realm = jwt.getClaimAsMap("realm_access");
        if (realm != null && realm.get("roles") instanceof Collection<?> roles) {
            for (String candidate : List.of("ADMIN", "TEACHER", "STUDENT")) {
                if (roles.stream().anyMatch(x -> candidate.equalsIgnoreCase(String.valueOf(x)))) {
                    return candidate;
                }
            }
        }
        return null;
    }
}
