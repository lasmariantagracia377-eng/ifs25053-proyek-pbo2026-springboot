package org.delcom.ifs25053proyekpbo2026springboot.adapter.ai;

import java.time.Duration;
import java.util.Map;

/**
 * Kontrak transport HTTP untuk memanggil layanan AI eksternal.
 */
public interface AiHttpTransport {

    HttpResult post(String url, Map<String, String> headers, String body, Duration connectTimeout, Duration requestTimeout);

    record HttpResult(int statusCode, String body) {
    }
}
