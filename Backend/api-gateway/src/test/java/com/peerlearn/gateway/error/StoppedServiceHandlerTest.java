package com.peerlearn.gateway.error;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.net.ConnectException;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class StoppedServiceHandlerTest {

    private final StoppedServiceHandler handler = new StoppedServiceHandler();

    @Test
    void stoppedServiceGives503() {
        assertThatThrownBy(() -> handler.handle(null, new RuntimeException(new ConnectException("refused"))).block())
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> org.assertj.core.api.Assertions.assertThat(e.getStatusCode().value()).isEqualTo(503));
    }

    @Test
    void otherErrorsAreNotChanged() {
        assertThatThrownBy(() -> handler.handle(null, new IllegalStateException("bug")).block())
                .isInstanceOf(IllegalStateException.class);
    }
}
