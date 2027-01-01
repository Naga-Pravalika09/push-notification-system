package push_notification_system.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import push_notification_system.entity.AppUser;
import push_notification_system.enums.UserRole;
import push_notification_system.repository.AppUserRepository;

import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class FirebaseJwtDecoder implements JwtDecoder {
    private static final Logger log =
            LoggerFactory.getLogger(FirebaseJwtDecoder.class);

    private final FirebaseAuth firebaseAuth;
    private final AppUserRepository appUserRepository;

    public FirebaseJwtDecoder(
            FirebaseAuth firebaseAuth,
            AppUserRepository appUserRepository) {

        this.firebaseAuth = firebaseAuth;
        this.appUserRepository = appUserRepository;
    }

    @Override
    public Jwt decode(String token) {

        try {
            // Verify the Firebase token before trusting its identity.
            FirebaseToken verifiedToken =
                    firebaseAuth.verifyIdToken(token, true);

            String firebaseUid = verifiedToken.getUid();

            // Resolve the verified identity to an application user.
            AppUser user = appUserRepository
                    .findByFirebaseUid(firebaseUid)
                    .orElseThrow(() ->
                            new BadJwtException(
                                    "Firebase account is not linked"
                            )
                    );

            if (user.getRole() == UserRole.SERVICE) {
                throw new BadJwtException("Browser identities cannot be service accounts");
            }

            Number issuedAt = (Number) verifiedToken
                    .getClaims()
                    .get("iat");

            Number expiresAt = (Number) verifiedToken
                    .getClaims()
                    .get("exp");

            if (issuedAt == null || expiresAt == null) {
                throw new BadJwtException(
                        "Missing token timestamps"
                );
            }

            // Use the database role for application authorization.
            return Jwt.withTokenValue(token)
                    .header("alg", "RS256")
                    .subject(user.getId().toString())
                    .claim("firebase_uid", firebaseUid)
                    .claim("roles", List.of(user.getRole().name()))
                    .issuedAt(Instant.ofEpochSecond(
                            issuedAt.longValue()
                    ))
                    .expiresAt(Instant.ofEpochSecond(
                            expiresAt.longValue()
                    ))
                    .build();

        } catch (FirebaseAuthException ex) {

            log.error(
                    "Firebase token verification failed. Error code: {}",
                    ex.getAuthErrorCode()
            );

            throw new BadJwtException(
                    "Invalid Firebase authentication token",
                    ex
            );
        }
    }
}