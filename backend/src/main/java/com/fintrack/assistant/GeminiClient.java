package com.fintrack.assistant;

import java.time.Duration;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Minimal REST client for Gemini generateContent. The API key only lives in the
 * backend (GEMINI_API_KEY) and travels in the x-goog-api-key header.
 * Requests and responses are kept as plain maps so fields the API adds
 * (for example thought signatures) are sent back untouched.
 */
@Component
public class GeminiClient {

    private final RestClient http;
    private final String apiKey;
    private final String model;

    @Autowired
    public GeminiClient(@Value("${app.gemini.base-url}") String baseUrl,
            @Value("${app.gemini.api-key:}") String apiKey, @Value("${app.gemini.model}") String model) {
        this(RestClient.builder().requestFactory(timeouts()), baseUrl, apiKey, model);
    }

    GeminiClient(RestClient.Builder builder, String baseUrl, String apiKey, String model) {
        this.http = builder.baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.strip();
        this.model = model;
    }

    public boolean isConfigured() {
        return !apiKey.isEmpty();
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> generateContent(Map<String, Object> request) {
        return http.post()
            .uri("/models/{model}:generateContent", model)
            .header("x-goog-api-key", apiKey)
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(Map.class);
    }

    private static SimpleClientHttpRequestFactory timeouts() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(60));
        return factory;
    }
}
