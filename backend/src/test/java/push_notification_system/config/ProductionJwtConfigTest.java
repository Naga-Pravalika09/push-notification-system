package push_notification_system.config;

import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseToken;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import push_notification_system.entity.AppUser;
import push_notification_system.enums.UserRole;
import push_notification_system.repository.AppUserRepository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductionJwtConfigTest {

    private static final String MACHINE_ISSUER = "https://service.example.test";
    private static final String FIREBASE_ISSUER = "https://securetoken.google.com/test-project";
    private static final String AUDIENCE = "push-notification-api";
    private static final String SUBJECT = "notification-service";
    private static final long SERVICE_ID = 77L;

    private final FirebaseApp app = mock(FirebaseApp.class);
    private final FirebaseOptions options = mock(FirebaseOptions.class);
    private final FirebaseAuth firebaseAuth = mock(FirebaseAuth.class);
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final NimbusJwtDecoder machine = mock(NimbusJwtDecoder.class);
    private final AtomicReference<OAuth2TokenValidator<Jwt>> validator =
            new AtomicReference<>();

    @BeforeEach
    void setUp() {
        when(app.getOptions()).thenReturn(options);
        when(options.getProjectId()).thenReturn("test-project");
        doAnswer(invocation -> {
            validator.set(invocation.getArgument(0));
            return null;
        }).when(machine).setJwtValidator(any());
    }

    // Mock external verifier construction so the tests never need Firebase
    // credentials, an OIDC discovery endpoint, a JWKS URL, or network access.
    private JwtDecoder configured(String issuer, String audience,
                                  String subject, Long serviceId) {
        try (MockedStatic<FirebaseAuth> firebaseStatic = mockStatic(FirebaseAuth.class);
             MockedStatic<NimbusJwtDecoder> machineStatic = mockStatic(NimbusJwtDecoder.class)) {
            firebaseStatic.when(() -> FirebaseAuth.getInstance(app)).thenReturn(firebaseAuth);

            var builder = mock(NimbusJwtDecoder.JwkSetUriJwtDecoderBuilder.class);
            machineStatic.when(() -> NimbusJwtDecoder.withIssuerLocation(issuer))
                    .thenReturn(builder);
            when(builder.build()).thenReturn(machine);

            return new ProductionJwtConfig().jwtDecoder(
                    app, users, issuer, audience, subject, serviceId);
        }
    }

    private JwtDecoder configuredMachine() {
        return configured(MACHINE_ISSUER, AUDIENCE, SUBJECT, SERVICE_ID);
    }

    // A synthetic, signed fixture for issuer routing only. The configured
    // verifier is mocked; these tests do not claim to test its cryptography.
    private String routingToken(String issuer) throws JOSEException {
        var claims = new JWTClaimsSet.Builder()
                .issuer(issuer)
                .subject(SUBJECT)
                .build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(new byte[32])); // test-only key, never used by the app
        return jwt.serialize();
    }

    private Jwt verifiedJwt(String token, String issuer, String subject,
                            List<String> audience, Instant expiry) {
        Jwt.Builder builder = Jwt.withTokenValue(token)
                .header("alg", "RS256")
                .issuer(issuer)
                .subject(subject)
                .issuedAt(Instant.now().minusSeconds(600))
                .claim("roles", List.of("OPS"));
        if (audience != null) {
            builder.audience(audience);
        }
        if (expiry != null) {
            builder.expiresAt(expiry);
        }
        return builder.build();
    }

    private AppUser account(long id, UserRole role) {
        AppUser user = mock(AppUser.class);
        when(user.getId()).thenReturn(id);
        when(user.getRole()).thenReturn(role);
        return user;
    }

    private void stubFirebaseIdentity(String token) throws Exception {
        FirebaseToken identity = mock(FirebaseToken.class);
        when(firebaseAuth.verifyIdToken(token, true)).thenReturn(identity);
        when(identity.getUid()).thenReturn("firebase-test-uid");
        long now = Instant.now().getEpochSecond();
        when(identity.getClaims()).thenReturn(Map.of("iat", now, "exp", now + 300));
        doReturn(Optional.of(account(45L, UserRole.OPS))).when(users).findByFirebaseUid("firebase-test-uid");
    }

    @Test
    void browserOnlyConfigurationUsesVerifiedFirebaseIdentity() throws Exception {
        JwtDecoder decoder = configured("", "", "", 0L);
        stubFirebaseIdentity("browser-token");

        Jwt result = decoder.decode("browser-token");

        assertEquals("45", result.getSubject());
        assertEquals(List.of("OPS"), result.getClaimAsStringList("roles"));
        verify(firebaseAuth).verifyIdToken("browser-token", true);
        verifyNoInteractions(machine);
    }

    @Test
    void rejectsEachInvalidMachineConfiguration() {
        assertAll(
                () -> assertThrows(IllegalStateException.class,
                        () -> configured("http://service.example.test", AUDIENCE, SUBJECT, SERVICE_ID)),
                () -> assertThrows(IllegalStateException.class,
                        () -> configured(MACHINE_ISSUER, "", SUBJECT, SERVICE_ID)),
                () -> assertThrows(IllegalStateException.class,
                        () -> configured(MACHINE_ISSUER, AUDIENCE, "", SERVICE_ID)),
                () -> assertThrows(IllegalStateException.class,
                        () -> configured(MACHINE_ISSUER, AUDIENCE, SUBJECT, 0L)),
                () -> assertThrows(IllegalStateException.class,
                        () -> configured(FIREBASE_ISSUER, AUDIENCE, SUBJECT, SERVICE_ID))
        );
        verifyNoInteractions(machine);
    }

    @Test
    void jwtValidatorEnforcesIssuerExpiryAudienceAndSubject() {
        configuredMachine();

        OAuth2TokenValidator<Jwt> check = validator.get();
        assertNotNull(check);
        Instant future = Instant.now().plusSeconds(300);

        assertFalse(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                SUBJECT, List.of(AUDIENCE), future)).hasErrors());

        assertAll(
                () -> assertTrue(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                        SUBJECT, List.of(AUDIENCE), null)).hasErrors()),
                () -> assertTrue(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                        SUBJECT, null, future)).hasErrors()),
                () -> assertTrue(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                        SUBJECT, List.of("wrong-audience"), future)).hasErrors()),
                () -> assertTrue(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                        "wrong-subject", List.of(AUDIENCE), future)).hasErrors()),
                () -> assertTrue(check.validate(verifiedJwt("fixture", "https://other.example.test",
                        SUBJECT, List.of(AUDIENCE), future)).hasErrors()),
                () -> assertTrue(check.validate(verifiedJwt("fixture", MACHINE_ISSUER,
                        SUBJECT, List.of(AUDIENCE), Instant.now().minusSeconds(120))).hasErrors())
        );
    }

    @Test
    void routesDifferentIssuerThroughFirebaseAndUsesDatabaseRole() throws Exception {
        JwtDecoder decoder = configuredMachine();
        String token = routingToken(FIREBASE_ISSUER);
        stubFirebaseIdentity(token);

        Jwt result = decoder.decode(token);

        assertEquals("45", result.getSubject());
        assertEquals(List.of("OPS"), result.getClaimAsStringList("roles"));
        verify(firebaseAuth).verifyIdToken(token, true);
        verify(machine, never()).decode(anyString());
    }

    @Test
    void rejectsMalformedJwtBeforeCallingEitherVerifier() {
        JwtDecoder decoder = configuredMachine();

        assertThrows(BadJwtException.class, () -> decoder.decode("not-a-jwt"));

        verify(machine, never()).decode(anyString());
        verifyNoInteractions(firebaseAuth);
        verifyNoInteractions(users);
    }

    @Test
    void mapsVerifiedMachineIdentityToDatabaseServiceRole() throws Exception {
        JwtDecoder decoder = configuredMachine();
        String token = routingToken(MACHINE_ISSUER);
        when(machine.decode(token)).thenReturn(verifiedJwt(token, MACHINE_ISSUER,
                SUBJECT, List.of(AUDIENCE), Instant.now().plusSeconds(300)));
        doReturn(Optional.of(account(SERVICE_ID, UserRole.SERVICE))).when(users).findById(SERVICE_ID);

        Jwt result = decoder.decode(token);

        assertEquals(token, result.getTokenValue());
        assertEquals(Long.toString(SERVICE_ID), result.getSubject());
        assertEquals(List.of(UserRole.SERVICE.name()), result.getClaimAsStringList("roles"));
        assertEquals(List.of(AUDIENCE), result.getAudience());
        verify(machine).decode(token);
        verifyNoInteractions(firebaseAuth);
    }

    @Test
    void rejectsMissingOrNonServiceMachineAccounts() throws Exception {
        JwtDecoder decoder = configuredMachine();
        String token = routingToken(MACHINE_ISSUER);
        when(machine.decode(token)).thenReturn(verifiedJwt(token, MACHINE_ISSUER,
                SUBJECT, List.of(AUDIENCE), Instant.now().plusSeconds(300)));

        when(users.findById(SERVICE_ID)).thenReturn(Optional.empty());
        assertThrows(BadJwtException.class, () -> decoder.decode(token));

        doReturn(Optional.of(account(SERVICE_ID, UserRole.OPS))).when(users).findById(SERVICE_ID);
        assertThrows(BadJwtException.class, () -> decoder.decode(token));
    }

    @Test
    void invalidMachineSignatureCannotReachDatabaseMapping() throws Exception {
        JwtDecoder decoder = configuredMachine();
        String token = routingToken(MACHINE_ISSUER);
        when(machine.decode(token)).thenThrow(new BadJwtException("Signature rejected"));

        assertThrows(BadJwtException.class, () -> decoder.decode(token));

        verify(machine).decode(token);
        verifyNoInteractions(users);
        verifyNoInteractions(firebaseAuth);
    }
}

