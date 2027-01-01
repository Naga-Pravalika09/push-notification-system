package push_notification_system.config;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.nimbusds.jwt.JWTParser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.*;
import push_notification_system.entity.AppUser;
import push_notification_system.enums.UserRole;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.security.FirebaseJwtDecoder;

import java.text.ParseException;
import java.util.List;

@Configuration
@Profile({"prod", "staging"})
public class ProductionJwtConfig {
    @Bean
    JwtDecoder jwtDecoder(FirebaseApp app, AppUserRepository users,
            @Value("${app.service-jwt.issuer:}") String issuer,
            @Value("${app.service-jwt.audience:}") String audience,
            @Value("${app.service-jwt.subject:}") String subject,
            @Value("${app.service-jwt.user-id:0}") Long serviceUserId) {
        JwtDecoder firebase = new FirebaseJwtDecoder(FirebaseAuth.getInstance(app), users);
        // Only an explicitly configured machine identity may obtain the SERVICE role.
        if (issuer.isBlank()) {
            return firebase;
        }
        if (!issuer.startsWith("https://") || audience.isBlank() || subject.isBlank()
                || serviceUserId <= 0 || issuer.equals("https://securetoken.google.com/" + app.getOptions().getProjectId())) {
            throw new IllegalStateException("Invalid service JWT configuration");
        }
        NimbusJwtDecoder machine = NimbusJwtDecoder.withIssuerLocation(issuer).build();
        machine.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer),
                jwt -> jwt.getExpiresAt() != null && jwt.getAudience() != null
                        && jwt.getAudience().contains(audience) && subject.equals(jwt.getSubject())
                    ? OAuth2TokenValidatorResult.success()
                    : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid service identity", null))));
        return token -> {
            String tokenIssuer;
            try {
                // Unverified issuer is used ONLY to select a verifier.
                tokenIssuer = JWTParser.parse(token).getJWTClaimsSet().getIssuer();
            } catch (ParseException ex) {
                throw new BadJwtException("Malformed JWT", ex);
            }
            if (!issuer.equals(tokenIssuer)) {
                return firebase.decode(token);
            }
            Jwt verified = machine.decode(token);
            AppUser user = users.findById(serviceUserId)
                    .filter(u -> u.getRole() == UserRole.SERVICE)
                    .orElseThrow(() -> new BadJwtException("Service identity not provisioned"));
            return Jwt.withTokenValue(verified.getTokenValue())
                    .headers(h -> h.putAll(verified.getHeaders()))
                    .claims(c -> c.putAll(verified.getClaims()))
                    .subject(user.getId().toString())
                    .claim("roles", List.of(UserRole.SERVICE.name()))
                    .build();
        };
    }
}
