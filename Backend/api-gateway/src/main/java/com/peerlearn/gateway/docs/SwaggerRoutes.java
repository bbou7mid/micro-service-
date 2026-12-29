package com.peerlearn.gateway.docs;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * Swagger centralise : /docs/{service} donne la documentation de chaque microservice.
 * L'adresse interne du service est remplacee par celle de la gateway, pour que "Try it out" passe par elle.
 */
@Configuration
public class SwaggerRoutes {

    static final List<String> SERVICES = List.of(
            "auth", "profile", "course-resource", "tutoring", "assessment", "analytics", "forum-chat", "ai",
            "notification");

    @Bean
    public RouteLocator swaggerDocs(RouteLocatorBuilder builder, ObjectMapper json) {
        RouteLocatorBuilder.Builder routes = builder.routes();
        for (String service : SERVICES) {
            routes.route("docs-" + service, r -> r.path("/docs/" + service)
                    .filters(f -> f.setPath("/v3/api-docs")
                            .modifyResponseBody(String.class, String.class,
                                    (exchange, body) -> Mono.justOrEmpty(useGateway(json, body))))
                    .uri("lb://" + service));
        }
        return routes.build();
    }

    static String useGateway(ObjectMapper json, String body) {
        if (body == null) {
            return null;
        }
        try {
            JsonNode doc = json.readTree(body);
            if (doc instanceof ObjectNode object && object.has("openapi")) {
                object.putArray("servers").addObject().put("url", "/").put("description", "API Gateway");
                return json.writeValueAsString(object);
            }
            return body;
        } catch (JsonProcessingException e) {
            return body;
        }
    }
}
