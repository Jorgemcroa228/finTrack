package com.fintrack.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class GeminiClientTest {

    @Test
    void postsToGenerateContentWithTheKeyInTheHeader() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        GeminiClient client = new GeminiClient(builder, "https://gemini.test/v1beta", "key-123", "gemini-test");
        server.expect(requestTo("https://gemini.test/v1beta/models/gemini-test:generateContent"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("x-goog-api-key", "key-123"))
            .andExpect(jsonPath("$.contents[0].parts[0].text").value("Hola"))
            .andRespond(withSuccess("{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hola!\"}]}}]}",
                MediaType.APPLICATION_JSON));

        Map<String, Object> response = client.generateContent(
            Map.of("contents", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", "Hola"))))));

        assertThat(response.toString()).contains("Hola!");
        server.verify();
    }

    @Test
    void isNotConfiguredWithoutKey() {
        assertThat(new GeminiClient(RestClient.builder(), "https://gemini.test", " ", "m").isConfigured()).isFalse();
        assertThat(new GeminiClient(RestClient.builder(), "https://gemini.test", "k", "m").isConfigured()).isTrue();
    }
}
