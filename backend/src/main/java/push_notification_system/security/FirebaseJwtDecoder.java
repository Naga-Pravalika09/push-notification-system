package push_notification_system.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import push_notification_system.entity.AppUser;
import push_notification_system.repository.AppUserRepository;

import java.time.Instant;
import java.util.List;

public class FirebaseJwtDecoder implements JwtDecoder {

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

            throw new BadJwtException(
                    "Invalid Firebase authentication token",
                    ex
            );
        }
    }
}