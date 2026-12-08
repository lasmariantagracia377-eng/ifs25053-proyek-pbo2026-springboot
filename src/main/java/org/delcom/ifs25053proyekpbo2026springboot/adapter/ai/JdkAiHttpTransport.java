package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import org.delcom.ifs25053proyekpbo2026springboot.domain.exception.AiUnavailableException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

/**
 * Implementasi AiHttpTransport menggunakan java.net.http.HttpClient bawaan JDK.
 */
public class JdkAiHttpTransport implements AiHttpTransport {

    @Override
    public HttpResult post(
            String url,
            Map<String, String> headers,
            String body,
            Duration connectTimeout,
            Duration requestTimeout
    ) {
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(connectTimeout)
                .build();
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(requestTimeout)
                .POST(HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(reqBuilder::header);

        try {
            HttpResponse<String> response = client.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofString());
            return new HttpResult(response.statusCode(), response.body());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AiUnavailableException("Permintaan ke AI terinterupsi", e);
        } catch (IOException e) {
            throw new AiUnavailableException("Gagal menghubungi server AI", e);
        }
    }
}
