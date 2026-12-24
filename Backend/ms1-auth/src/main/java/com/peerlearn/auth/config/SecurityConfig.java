package com.peerlearn.auth.config;

import com.peerlearn.auth.security.KeycloakTokenVerifier;
import com.peerlearn.auth.security.CurrentUserProvider;
import com.peerlearn.auth.security.HeaderAndJwtCurrentUserProvider;
import com.peerlearn.auth.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.context.annotation.RequestScope;

@Configuration
@Import(KeycloakTokenVerifier.class)
@EnableConfigurationProperties(KeycloakProperties.class)
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @RequestScope
    public CurrentUserProvider currentUserProvider(HttpServletRequest request, JwtService jwtService) {
        return new HeaderAndJwtCurrentUserProvider(request, jwtService);
    }
}
