package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JdkAiHttpTransportTest {

    @Test
    void postsJsonAndHandlesIoAndInterruptedErrors() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/messages", exchange -> {
            byte[] resp = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/messages";
            JdkAiHttpTransport transport = new JdkAiHttpTransport();
            AiHttpTransport.HttpResult res = transport.post(
                    url, Map.of("content-type", "application/json"), "{}", Duration.ofSeconds(2), Duration.ofSeconds(2));
            assertThat(res.statusCode()).isEqualTo(200);
            assertThat(res.body()).isEqualTo("{\"ok\":true}");

            Thread.currentThread().interrupt();
            try {
                assertThatThrownBy(() -> transport.post(url, Map.of(), "{}", Duration.ofSeconds(2), Duration.ofSeconds(2)))
                        .isInstanceOf(AiUnavailableException.class);
            } finally {
                Thread.interrupted();
            }
        } finally {
            server.stop(0);
        }

        JdkAiHttpTransport transport = new JdkAiHttpTransport();
        assertThatThrownBy(() -> transport.post(
                "http://127.0.0.1:1/unreachable", Map.of(), "{}", Duration.ofSeconds(1), Duration.ofSeconds(1)))
                .isInstanceOf(AiUnavailableException.class);
    }
}
