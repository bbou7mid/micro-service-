package esprit.peerlearn.tutoring_service.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Stateless. L'authentification est faite par {@link PlatformAuthFilter}
 * (JWT PeerLearn HS256 ou en-tetes X-User-* propages par la gateway).
 * Sans identite : 401.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain filterChain(
            HttpSecurity http,
            ObjectMapper objectMapper,
            @Value("${auth.jwt.secret:peerlearn-dev-secret-key-change-in-production-2026-mt41}") String secret,
            @Value("${auth.keycloak.enabled:false}") boolean keycloakEnabled) throws Exception {

        PlatformAuthFilter platformAuthFilter = new PlatformAuthFilter(objectMapper, secret, keycloakEnabled);

        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/error", "/actuator/**", "/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/tutoring/requests").hasAnyRole("STUDENT", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/tutoring/sessions/*/rating").hasAnyRole("STUDENT", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/tutoring/requests/*/accept").hasAnyRole("STUDENT", "TEACHER", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/tutoring/sessions/*/status").hasAnyRole("STUDENT", "TEACHER", "ADMIN")
                .anyRequest().authenticated())
            .addFilterBefore(platformAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
