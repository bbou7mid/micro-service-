package com.peerlearn.gateway.docs;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SwaggerRoutesTest {

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void internalAddressIsReplacedByTheGateway() {
        String doc = SwaggerRoutes.useGateway(json,
                "{\"openapi\":\"3.0.1\",\"servers\":[{\"url\":\"http://172.18.0.12:8085\"}],\"paths\":{}}");
        assertThat(doc).doesNotContain("172.18.0.12").contains("\"url\":\"/\"").contains("paths");
    }

    @Test
    void otherAnswersAreNotChanged() {
        assertThat(SwaggerRoutes.useGateway(json, "{\"status\":503}")).isEqualTo("{\"status\":503}");
        assertThat(SwaggerRoutes.useGateway(json, "erreur")).isEqualTo("erreur");
    }
}
