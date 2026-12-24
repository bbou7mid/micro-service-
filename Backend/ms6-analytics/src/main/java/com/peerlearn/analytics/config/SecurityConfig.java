package com.peerlearn.analytics.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.peerlearn.analytics.security.CurrentUserProvider;
import com.peerlearn.analytics.security.HeaderCurrentUserProvider;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.annotation.RequestScope;

@Configuration
public class SecurityConfig {

    @Bean
    @RequestScope
    @ConditionalOnProperty(name = "analytics.security.mode", havingValue = "header", matchIfMissing = true)
    public CurrentUserProvider headerCurrentUserProvider(
            HttpServletRequest request,
            ObjectMapper objectMapper,
            @Value("${auth.jwt.secret:peerlearn-dev-secret-key-change-in-production-2026-mt41}") String jwtSecret,
            @Value("${auth.keycloak.enabled:false}") boolean keycloakEnabled
    ) {
        return new HeaderCurrentUserProvider(request, objectMapper, jwtSecret, keycloakEnabled);
    }
}
