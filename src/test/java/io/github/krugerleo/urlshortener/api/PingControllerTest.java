package io.github.krugerleo.urlshortener.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.junit.jupiter.api.Test;

class PingControllerTest {

    private final PingController controller = new PingController();

    @Test
    void respondeStatusOkComTimestamp() {
        Map<String, Object> body = controller.ping();

        assertThat(body).containsEntry("status", "ok");
        assertThat(body.get("timestamp")).isNotNull();
    }
}
