package push_notification_system.config;

import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import push_notification_system.repository.AppUserRepository;
import push_notification_system.security.FirebaseJwtDecoder;

import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

@Configuration
@Profile({"dev", "test"})
public class DevJwtConfig {

    @Bean
    public JwtDecoder jwtDecoder(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.issuer}") String issuer,
            @Value("${app.jwt.audience}") String audience,
            ObjectProvider<FirebaseApp> firebaseAppProvider,
            AppUserRepository appUserRepository) {

        // Configure the existing development JWT decoder.
        byte[] keyBytes = Base64.getDecoder().decode(secret);

        if (keyBytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret must contain at least 32 random bytes"
            );
        }

        SecretKeySpec key = new SecretKeySpec(
                keyBytes,
                "HmacSHA256"
        );

        NimbusJwtDecoder localDecoder = NimbusJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        OAuth2TokenValidator<Jwt> issuerValidator =
                JwtValidators.createDefaultWithIssuer(issuer);

        OAuth2TokenValidator<Jwt> claimsValidator = jwt -> {

            if (jwt.getExpiresAt() == null
                    || jwt.getSubject() == null
                    || jwt.getSubject().isBlank()
                    || jwt.getAudience() == null
                    || !jwt.getAudience().contains(audience)) {

                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error(
                                "invalid_token",
                                "Invalid or missing JWT claims",
                                null
                        )
                );
            }

            return OAuth2TokenValidatorResult.success();
        };

        localDecoder.setJwtValidator(
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        claimsValidator
                )
        );

        FirebaseApp firebaseApp =
                firebaseAppProvider.getIfAvailable();

        // Allow local JWT authentication without Firebase in mock mode.
        if (firebaseApp == null) {
            return localDecoder;
        }

        FirebaseJwtDecoder firebaseDecoder =
                new FirebaseJwtDecoder(
                        FirebaseAuth.getInstance(firebaseApp),
                        appUserRepository
                );

        // Accept independently verified local or Firebase tokens.
        return token -> {
            try {
                return localDecoder.decode(token);
            } catch (BadJwtException ex) {
                return firebaseDecoder.decode(token);
            }
        };
    }
}