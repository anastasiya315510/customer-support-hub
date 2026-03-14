package il.co.perfectahr.customersupporthub.config;

import il.co.perfectahr.customersupporthub.domain.Role;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.Collection;
import java.util.Collections;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Builds authentication from JWT: subject = username, custom "role" claim = ADMIN|AGENT|CUSTOMER.
 */
public class RoleJwtAuthenticationConverter implements Converter<Jwt, JwtAuthenticationToken> {

    @Override
    public JwtAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = authoritiesFrom(jwt);
        return new JwtAuthenticationToken(jwt, authorities);
    }

    private static Collection<GrantedAuthority> authoritiesFrom(Jwt jwt) {
        String roleStr = jwt.getClaimAsString("role");
        if (roleStr == null || roleStr.isBlank()) {
            return Collections.emptyList();
        }
        try {
            Role role = Role.valueOf(roleStr);
            return Stream.of(new SimpleGrantedAuthority("ROLE_" + role.name()))
                    .collect(Collectors.toList());
        } catch (IllegalArgumentException e) {
            return Collections.emptyList();
        }
    }
}
