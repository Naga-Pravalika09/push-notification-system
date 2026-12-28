package push_notification_system.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import push_notification_system.security.JwtRoleConverter;
import push_notification_system.security.SecurityErrorHandler;

// Configure stateless JWT authentication and endpoint permissions
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtRoleConverter jwtRoleConverter;
    private final SecurityErrorHandler securityErrorHandler;

    public SecurityConfig(
            JwtRoleConverter jwtRoleConverter,
            SecurityErrorHandler securityErrorHandler) {

        this.jwtRoleConverter = jwtRoleConverter;
        this.securityErrorHandler = securityErrorHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http) throws Exception {

        http
                // Bearer tokens are sent through the Authorization header
                .csrf(AbstractHttpConfigurer::disable)

                .formLogin(AbstractHttpConfigurer::disable)

                .httpBasic(AbstractHttpConfigurer::disable)

                // Each request must authenticate independently
                .sessionManagement(session -> session
                        .sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS
                        )
                )

                .authorizeHttpRequests(auth -> auth

                        // Public application health check
                        .requestMatchers(
                                HttpMethod.GET,
                                "/actuator/health"
                        ).permitAll()
                        // Allow authenticated application users to view their profile.
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/me"
                        ).hasAnyRole("USER", "OPS", "SUPPORT")

                        // Users manage their own registered devices
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/devices"
                        ).hasAnyRole("USER", "OPS", "SUPPORT")

                        .requestMatchers(
                                HttpMethod.DELETE,
                                "/api/devices/*"
                        ).hasAnyRole("USER", "OPS", "SUPPORT")

                        // Operations users manage templates
                        .requestMatchers(
                                "/api/push-templates",
                                "/api/push-templates/**"
                        ).hasRole("OPS")

                        // Only operations users send test notifications
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/notifications/test"
                        ).hasRole("OPS")

                        // External services trigger notifications
                        .requestMatchers(
                                HttpMethod.POST,
                                "/api/notifications"
                        ).hasRole("SERVICE")

                        // Operations and support users investigate history
                        .requestMatchers(
                                HttpMethod.GET,
                                "/api/notifications",
                                "/api/notifications/**",
                                "/api/dashboard"
                        ).hasAnyRole("OPS", "SUPPORT")

                        // Block endpoints without an explicit access rule
                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtRoleConverter
                                )
                        )
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler)
                )

                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(securityErrorHandler)
                        .accessDeniedHandler(securityErrorHandler)
                );

        return http.build();
    }
}