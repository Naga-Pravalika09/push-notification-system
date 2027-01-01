package push_notification_system.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.BadJwtException;
import push_notification_system.entity.AppUser;
import push_notification_system.enums.UserRole;
import push_notification_system.repository.AppUserRepository;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FirebaseJwtDecoderTest {
    private final FirebaseAuth auth = mock(FirebaseAuth.class);
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final FirebaseJwtDecoder decoder = new FirebaseJwtDecoder(auth, users);

    private FirebaseToken verified() throws Exception {
        FirebaseToken token = mock(FirebaseToken.class);
        when(auth.verifyIdToken("signed-token", true)).thenReturn(token);
        when(token.getUid()).thenReturn("firebase-uid");
        return token;
    }

    @Test
    void mapsVerifiedUidAndUsesDatabaseRoleNotProviderClaims() throws Exception {
        FirebaseToken token = verified();
        long now = Instant.now().getEpochSecond();
        when(token.getClaims()).thenReturn(Map.of("iat", now, "exp", now + 300, "roles", List.of("SERVICE")));
        AppUser user = mock(AppUser.class);
        when(user.getId()).thenReturn(42L);
        when(user.getRole()).thenReturn(UserRole.USER);
        when(users.findByFirebaseUid("firebase-uid")).thenReturn(Optional.of(user));
        var jwt = decoder.decode("signed-token");
        assertEquals("42", jwt.getSubject());
        assertEquals(List.of("USER"), jwt.getClaimAsStringList("roles"));
        verify(auth).verifyIdToken("signed-token", true);
    }

    @Test
    void rejectsUnlinkedIdentity() throws Exception {
        verified();
        when(users.findByFirebaseUid("firebase-uid")).thenReturn(Optional.empty());
        assertThrows(BadJwtException.class, () -> decoder.decode("signed-token"));
    }

    @Test
    void browserCannotBecomeServiceAccount() throws Exception {
        verified();
        AppUser user = mock(AppUser.class);
        when(user.getRole()).thenReturn(UserRole.SERVICE);
        when(users.findByFirebaseUid("firebase-uid")).thenReturn(Optional.of(user));
        assertThrows(BadJwtException.class, () -> decoder.decode("signed-token"));
    }
}
