package push_notification_system.security;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import push_notification_system.enums.UserRole;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

// Convert trusted JWT roles into Spring Security authorities
@Component
public class JwtRoleConverter
        implements Converter<Jwt, AbstractAuthenticationToken> {

    private static final Set<String> ALLOWED_ROLES =
            Arrays.stream(UserRole.values())
                    .map(Enum::name)
                    .collect(Collectors.toUnmodifiableSet());

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {

        Object claim = jwt.getClaims().get("roles");

        // Ignore missing or malformed role claims
        Collection<?> roles = claim instanceof Collection<?> values
                ? values
                : List.of();

        List<SimpleGrantedAuthority> authorities = roles.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .filter(ALLOWED_ROLES::contains)
                .distinct()
                .map(role -> new SimpleGrantedAuthority(
                        "ROLE_" + role
                ))
                .toList();

        return new JwtAuthenticationToken(
                jwt,
                authorities,
                jwt.getSubject()
        );
    }
}