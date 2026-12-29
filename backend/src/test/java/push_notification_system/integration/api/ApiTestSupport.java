package push_notification_system.integration.api;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;
import push_notification_system.config.MySqlTestConfiguration;
import push_notification_system.entity.AppUser;
import push_notification_system.enums.UserRole;
import push_notification_system.repository.AppUserRepository;

import java.time.Instant;
import java.util.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(MySqlTestConfiguration.class)
@Transactional
abstract class ApiTestSupport {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate sql;
    @Autowired AppUserRepository users;
    @Value("${app.jwt.secret}") String key;
    @Value("${app.jwt.issuer}") String issuer;
    @Value("${app.jwt.audience}") String audience;
    long userId;
    String user, ops, support, service;
    static final String T = "/api/push-templates";
    static final String N = "/api/notifications";
    static final String D = "/api/devices";
    static final String TEMPLATE = """
            {"name":"shipping","title":"Order {{id}}","body":"Shipped"}
            """;
    static final String DEVICE = """
            {"token":"test-web","platform":"WEB"}
            """;

    @BeforeEach
    void identities() throws Exception {
        userId = account(UserRole.USER);
        user = token(userId, "USER");
        ops = token(account(UserRole.OPS), "OPS");
        support = token(account(UserRole.SUPPORT), "SUPPORT");
        service = token(account(UserRole.SERVICE), "SERVICE");
    }

    long account(UserRole role) {
        return users.saveAndFlush(new AppUser(role.name(), UUID.randomUUID() + "@example.test", role)).getId();
    }

    String token(long id, String role) throws Exception {
        return sign(id, List.of(role), issuer, audience, 300);
    }

    // Exercise the real JWT decoder and role converter.
    String sign(long id, Object roles, String iss, String aud, int lifetime) throws Exception {
        var claims = new JWTClaimsSet.Builder().subject(Long.toString(id))
                .issuer(iss).audience(aud).claim("roles", roles)
                .expirationTime(Date.from(Instant.now().plusSeconds(lifetime))).build();
        var jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        jwt.sign(new MACSigner(Base64.getDecoder().decode(key)));
        return jwt.serialize();
    }

    ResultActions call(MockHttpServletRequestBuilder request, String jwt) throws Exception {
        return mvc.perform(request.header("Authorization", "Bearer " + jwt));
    }

    ResultActions send(String path, String jwt, String body) throws Exception {
        return call(post(path).contentType("application/json").content(body), jwt);
    }

    String trigger(long recipient) {
        return """
                {"userId":%d,"template":"shipping","variables":{"id":"42"}}
                """.formatted(recipient);
    }
}
