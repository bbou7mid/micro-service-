package tn.esprit.peerlearn.ms3courseresource.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // Mode local : tests Swagger sans authentification
    @Bean
    @Profile("!docker & !integration")
    public SecurityFilterChain localSecurity(HttpSecurity http)
            throws Exception {

        return http
                .csrf(csrf -> csrf.disable())
                .authorizeHttpRequests(auth ->
                        auth.anyRequest().permitAll())
                .build();
    }

    // Modes Docker et integration
    @Bean
    @Profile("docker | integration")
    public SecurityFilterChain securedFilterChain(
            HttpSecurity http,
            JwtDecoder jwtDecoder) throws Exception {

        return http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(
                                SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth

                        .requestMatchers(
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health",
                                "/actuator/info",
                                "/actuator/prometheus",
                                "/error" // sinon une erreur 400 devient 403
                        ).permitAll()

                        .requestMatchers(
                                HttpMethod.GET, "/api/**"
                        ).hasAnyRole("STUDENT", "TEACHER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.POST, "/api/**"
                        ).hasAnyRole("TEACHER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.PUT, "/api/**"
                        ).hasAnyRole("TEACHER", "ADMIN")

                        .requestMatchers(
                                HttpMethod.DELETE, "/api/**"
                        ).hasRole("ADMIN")

                        .anyRequest().denyAll()
                )

                .oauth2ResourceServer(oauth2 ->
                        oauth2.jwt(jwt -> jwt
                                .decoder(jwtDecoder)
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter())))

                .build();
    }

    // JWT local HS256 ou Keycloak
    @Bean
    @Profile("docker | integration")
    public JwtDecoder jwtDecoder(
            @Value("${auth.keycloak.enabled:true}")
            boolean keycloakEnabled,

            @Value("${auth.jwt.secret:}")
            String secret,

            @Value("${auth.keycloak.issuer-uri:http://localhost:8180/realms/peerlearn}")
            String issuerUri,

            @Value("${auth.keycloak.jwk-set-uri:http://localhost:8180/realms/peerlearn/protocol/openid-connect/certs}")
            String jwkSetUri) {

        if (keycloakEnabled) {
            NimbusJwtDecoder decoder =
                    NimbusJwtDecoder.withJwkSetUri(jwkSetUri).build();
            decoder.setJwtValidator(
                    JwtValidators.createDefaultWithIssuer(issuerUri));
            return decoder;
        }

        byte[] secretBytes =
                secret.getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < 32) {
            throw new IllegalStateException(
                    "La cle JWT HS256 doit contenir au moins 32 octets"
            );
        }

        SecretKeySpec secretKey =
                new SecretKeySpec(secretBytes, "HmacSHA256");

        return NimbusJwtDecoder
                .withSecretKey(secretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
    }

    // Recuperation des roles
    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {

        JwtAuthenticationConverter converter =
                new JwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(jwt -> {

            List<GrantedAuthority> authorities =
                    new ArrayList<>();

            // Role du JWT local
            Object directRole = jwt.getClaim("role");

            if (directRole != null) {
                addRole(authorities, directRole.toString());
            }

            // Roles Keycloak
            Map<String, Object> realmAccess =
                    jwt.getClaimAsMap("realm_access");

            if (realmAccess != null) {

                Object roles = realmAccess.get("roles");

                if (roles instanceof Collection<?> roleList) {

                    for (Object role : roleList) {
                        addRole(authorities, role.toString());
                    }
                }
            }

            return authorities;
        });

        return converter;
    }

    private void addRole(
            List<GrantedAuthority> authorities,
            String role) {

        String normalizedRole =
                role.trim().toUpperCase(Locale.ROOT);

        if (normalizedRole.startsWith("ROLE_")) {
            normalizedRole = normalizedRole.substring(5);
        }

        if (List.of("STUDENT", "TEACHER", "ADMIN")
                .contains(normalizedRole)) {

            SimpleGrantedAuthority authority =
                    new SimpleGrantedAuthority(
                            "ROLE_" + normalizedRole);

            if (!authorities.contains(authority)) {
                authorities.add(authority);
            }
        }
    }
}
