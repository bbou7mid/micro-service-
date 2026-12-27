package com.peerlearn.config;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTests {

    @Autowired
    private TestRestTemplate http;

    @Test
    void givesTheSharedAndTheOwnConfigurationOfAService() {
        JsonNode body = http.getForObject("/assessment/docker", JsonNode.class);
        assertThat(body.findValuesAsText("name")).anyMatch(n -> n.contains("assessment.properties"))
            .anyMatch(n -> n.contains("application-docker.properties"));
        assertThat(body.findValue("app.assessment.pass-threshold").asText()).isEqualTo("50");
        assertThat(body.toString()).contains("management.endpoints.web.exposure.include");
    }
}
